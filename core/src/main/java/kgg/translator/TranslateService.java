package kgg.translator;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import kgg.translator.ocrtrans.ResRegion;
import kgg.translator.exception.NoTranslatorException;
import kgg.translator.exception.TranslateException;
import kgg.translator.parser.LanguageParser;
import kgg.translator.translator.Translator;
import kgg.translator.util.MinecraftStringUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * 统一翻译服务。
 * 核心特性：
 * 1. 异步非阻塞 (CompletableFuture + Virtual Threads)
 * 2. 结构脱水 (数字/# 提取，提高缓存命中率，降低 Token 消耗)
 * 3. 请求合并 (Pending Tasks 防止并发重复请求)
 * 4. 动态限流 (版本化令牌桶，支持热重载)
 * 5. 故障熔断 (Error Fuse)
 */
public class TranslateService {
    private static final Logger LOGGER = LogManager.getLogger(TranslateService.class);

    private static final Pattern MASK_PATTERN = Pattern.compile("([-+]?\\d*\\.?\\d+)|#");
    private static final Pattern NUMBER_PATTERN = Pattern.compile("[-+]?\\d*\\.?\\d+");

    private static final BlockingQueue<Token> SERVICE_POOL = new LinkedBlockingQueue<>();
    private static final AtomicInteger POOL_VERSION = new AtomicInteger(0);
    private static final ExecutorService EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();

    private static final Cache<TextKey, String> RESULT_CACHE = CacheBuilder.newBuilder()
            .maximumSize(1000)
            .build();

    private static final Cache<TextKey, Throwable> ERROR_FUSE = CacheBuilder.newBuilder()
            .expireAfterWrite(200, TimeUnit.SECONDS)
            .build();

    private static final Map<TextKey, TaskEntry> PENDING_TASKS = new ConcurrentHashMap<>();

    private static class TaskEntry {
        final CompletableFuture<String> future;
        @Nullable Consumer<String> callback;

        TaskEntry(CompletableFuture<String> future, @Nullable Consumer<String> callback) {
            this.future = future;
            this.callback = callback;
        }

        static TaskEntry of(CompletableFuture<String> future) {
            return new TaskEntry(future, null);
        }
    }

    private record TextKey(String text, String from, String to, String source) {}

    private record Token(Translator translator, int version) {}

    private record MaskedResult(String maskedText, List<String> elements) {}

    // ==================== 翻译入口 ====================

    /**
     * 统一翻译入口（异步）。
     */
    public static CompletableFuture<String> translate(String text, String source) {
        return translate(new TextKey(text, TranslatorConfig.from, TranslatorConfig.to, source), true).future;
    }

    /**
     * 统一翻译入口（异步，指定语言方向）。
     */
    public static CompletableFuture<String> translate(String text, String from, String to, String source) {
        return translate(new TextKey(text, from, to, source), true).future;
    }

    /**
     * 立即返回结果（同步兜底）。
     */
    public static String translateImmediately(String text, String source, Consumer<String> onReady) {
        TextKey key = new TextKey(text, TranslatorConfig.from, TranslatorConfig.to, source);
        if (notTranslatable(text, key.to)) {
            return text;
        }
        if (HELPER_FUSE.getIfPresent(key) != null) return text;

        TaskEntry entry = translate(key, true);
        if (onReady != null) {
            if (entry.callback == null) {
                entry.callback = onReady;
            } else {
                // callback 槽位已被其他调用方占用（相同文本的不同UI元素并发请求），
                // 将本次回调挂载到 future 上，翻译完成后所有调用方都能收到通知。
                entry.future.whenComplete((result, ex) -> {
                    if (ex == null && result != null) {
                        onReady.accept(result);
                    }
                });
            }
        }
        if (entry.future.isDone() && !entry.future.isCompletedExceptionally()) {
            // 结果已就绪，直接通过返回值传递，无需触发 callback。
            // callback 仅在「本次返回原文，后续异步翻译完成」时才应触发，用于通知调用方刷新 UI。
            return entry.future.getNow(text);
        }
        return text;
    }

    // ==================== 核心翻译逻辑 ====================

    private static TaskEntry translate(TextKey key, boolean allowMasking) {
        if (notTranslatable(key.text, key.to)) {
            return TaskEntry.of(CompletableFuture.completedFuture(key.text));
        }

        String cache = RESULT_CACHE.getIfPresent(key);
        if (cache != null) {
            return TaskEntry.of(CompletableFuture.completedFuture(cache));
        }

        Throwable error = ERROR_FUSE.getIfPresent(key);
        if (error != null) {
            LOGGER.debug("Fuse blocked: '{}' ({})", key.text, error.getMessage());
            return TaskEntry.of(CompletableFuture.failedFuture(error));
        }

        if (allowMasking && NUMBER_PATTERN.matcher(key.text).find()) {
            MaskedResult masked = mask(key.text);
            TextKey maskedKey = new TextKey(masked.maskedText(), key.from, key.to, key.source);

            CompletableFuture<String> composedFuture = translate(maskedKey, false).future.thenCompose(translatedTemplate -> {
                try {
                    return CompletableFuture.completedFuture(restore(translatedTemplate, masked.elements()));
                } catch (Exception e) {
                    LOGGER.warn("模板还原失败，回退全量翻译: {}", key.text);
                    return translate(key, false).future;
                }
            });
            TaskEntry entry = TaskEntry.of(composedFuture);
            // 当还原后的结果就绪时，触发 translateImmediately 设置的 callback（用于通知调用方刷新）
            composedFuture.whenComplete((result, ex) -> {
                if (ex == null && result != null && entry.callback != null) {
                    entry.callback.accept(result);
                }
            });
            return entry;
        }

        return PENDING_TASKS.computeIfAbsent(key, k -> {
            CompletableFuture<String> future = translateScheduled(k.text, k.from, k.to, k.source);
            TaskEntry entry = TaskEntry.of(future);
            future.whenComplete((result, ex) -> {
                PENDING_TASKS.remove(k);
                if (ex != null) {
                    Throwable cause = (ex instanceof CompletionException) ? ex.getCause() : ex;
                    ERROR_FUSE.put(k, cause);
                } else if (result != null) {
                    if (entry.callback != null) {
                        entry.callback.accept(result);
                    }
                    RESULT_CACHE.put(k, result);
                }
            });
            return entry;
        });
    }

    private static CompletableFuture<String> translateScheduled(String text, String from, String to, String source) {
        return CompletableFuture.supplyAsync(() -> {
            // 没有可用翻译器（未注册 / 未配置 / 未启用），立即报错，避免 take() 永久阻塞
            if (!TranslatorManager.isAvailable()) {
                LOGGER.warn("No available translator, returning original: '{}'", text);
                throw new CompletionException(new NoTranslatorException());
            }
            Token token = null;
            try {
                token = SERVICE_POOL.take();
                return TranslatorManager.translate(token.translator, text, from, to, source);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new CompletionException(new TranslateException("翻译请求被中断", e));
            } catch (Exception e) {
                if (e instanceof CompletionException) throw (CompletionException) e;
                LOGGER.error("Translation failed for: {}", text, e);
                throw new CompletionException(e);
            } finally {
                if (token != null) {
                    Token finalToken = token;
                    EXECUTOR.execute(() -> {
                        try {
                            Thread.sleep(1000L / Math.max(1, finalToken.translator.getQPS()));
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                        if (finalToken.version == POOL_VERSION.get()) {
                            SERVICE_POOL.add(finalToken);
                        }
                    });
                }
            }
        }, EXECUTOR);
    }

    // ==================== 数字脱水 ====================

    private static MaskedResult mask(String text) {
        List<String> elements = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        var matcher = MASK_PATTERN.matcher(text);
        int lastEnd = 0;
        while (matcher.find()) {
            sb.append(text, lastEnd, matcher.start());
            sb.append("#");
            elements.add(matcher.group());
            lastEnd = matcher.end();
        }
        sb.append(text.substring(lastEnd));
        return new MaskedResult(sb.toString(), elements);
    }

    private static String restore(String template, List<String> elements) {
        var matcher = Pattern.compile("#").matcher(template);
        List<Integer> offsets = new ArrayList<>();
        while (matcher.find()) {
            offsets.add(matcher.start());
        }

        if (offsets.size() != elements.size()) {
            throw new CompletionException(new TranslateException(
                    "Structure mismatch: expected " + elements.size() + " placeholders, found " + offsets.size()));
        }

        StringBuilder sb = new StringBuilder(template);
        for (int i = offsets.size() - 1; i >= 0; i--) {
            int start = offsets.get(i);
            sb.replace(start, start + 1, elements.get(i));
        }
        return sb.toString();
    }

    // ==================== 不可翻译判断 ====================

    public static boolean notTranslatable(String text) {
        return notTranslatable(text, TranslatorConfig.to);
    }

    private static boolean notTranslatable(String text, String to) {
        if (MinecraftStringUtil.isBlank(text)) {
            return true;
        }

        String stripped = MASK_PATTERN.matcher(text).replaceAll("").trim();
        if (stripped.isEmpty()) {
            return true;
        }

        try {
            var predicate = LanguageParser.getPredicate(to);
            return predicate != null && predicate.test(text);
        } catch (Exception e) {
            return false;
        }
    }

    // ==================== 服务控制 ====================

    // 预留：Helper 职能下沉后的长效熔断缓存
    private static final Cache<TextKey, Boolean> HELPER_FUSE = CacheBuilder.newBuilder()
            .expireAfterWrite(1, TimeUnit.MINUTES)
            .build();

    // ==================== OCR翻译 ====================

    /** OCR翻译器缓存。OCR是低频操作（用户主动触发），简单缓存+版本号校验即可。 */
    private static volatile Translator cachedOcrTranslator;
    private static volatile int cachedOcrTranslatorVersion = -1;

    /**
     * 查找一个支持OCR的已配置翻译器。结果按POOL_VERSION缓存。
     */
    @Nullable
    public static Translator getOcrTranslator() {
        int currentVersion = POOL_VERSION.get();
        if (cachedOcrTranslator != null && cachedOcrTranslatorVersion == currentVersion
                && cachedOcrTranslator.isConfigured() && cachedOcrTranslator.isEnabled()) {
            return cachedOcrTranslator;
        }
        for (Translator t : TranslatorManager.getTranslators()) {
            if (t.supportsOcr() && t.isConfigured() && t.isEnabled()) {
                LOGGER.info("OCR translator selected: {}", t.getName());
                cachedOcrTranslator = t;
                cachedOcrTranslatorVersion = currentVersion;
                return t;
            }
        }
        LOGGER.warn("No OCR-capable translator found");
        cachedOcrTranslator = null;
        return null;
    }

    /**
     * OCR图片翻译。自动查找支持OCR的翻译器，无需关心具体是哪个。
     */
    public static ResRegion[] ocrtrans(byte[] img) throws IOException {
        Translator translator = getOcrTranslator();
        if (translator == null) {
            throw new TranslateException("没有可用的OCR翻译器");
        }
        return TranslatorManager.ocrtrans(translator, img, TranslatorConfig.from, TranslatorConfig.to);
    }

    /**
     * 重启令牌池 (支持热更新)。
     */
    public static synchronized void reinitializePool() {
        int newVersion = POOL_VERSION.incrementAndGet();
        SERVICE_POOL.clear();
        for (Translator t : TranslatorManager.getTranslators()) {
            if (!t.isConfigured() || !t.isEnabled()) {
                continue;
            }
            int qps = Math.min(t.getQPS(), 50);
            for (int i = 0; i < qps; i++) {
                SERVICE_POOL.add(new Token(t, newVersion));
            }
        }
        LOGGER.info("Translator pool restarted (version {}), {} tokens",
                newVersion, SERVICE_POOL.size());
    }

    /**
     * 清空翻译缓存。
     */
    public static void clearCache() {
        long size = RESULT_CACHE.size();
        RESULT_CACHE.invalidateAll();
        ERROR_FUSE.invalidateAll();
        LOGGER.info("Translation cache cleared ({} entries)", size);
    }

    /**
     * 清空失败熔断缓存（仅清理 ERROR_FUSE），使之前失败的翻译可以重试。
     */
    public static void clearFailedCache() {
        long size = ERROR_FUSE.size();
        ERROR_FUSE.invalidateAll();
        LOGGER.info("Failed translation cache cleared ({} entries)", size);
    }
}