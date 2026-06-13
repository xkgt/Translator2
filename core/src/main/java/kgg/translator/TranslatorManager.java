package kgg.translator;

import kgg.translator.ocrtrans.ResRegion;
import kgg.translator.parser.LanguageParser;
import kgg.translator.translator.BaiduTranslator;
import kgg.translator.translator.OpenAITranslator;
import kgg.translator.translator.Translator;
import kgg.translator.translator.YouDaoTranslator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.*;
import java.util.function.Supplier;

/**
 * 翻译器管理器。
 * 负责翻译器实例的注册、创建和生命周期管理。
 */
public class TranslatorManager {
    private static final Logger LOGGER = LogManager.getLogger(TranslatorManager.class);
    private static final List<Translator> translators = new ArrayList<>();
    private static final Map<String, Supplier<Translator>> TRANSLATOR_BUILDER = new LinkedHashMap<>();

    static {
        TRANSLATOR_BUILDER.put("baidu", BaiduTranslator::new);
        TRANSLATOR_BUILDER.put("youdao", YouDaoTranslator::new);
        TRANSLATOR_BUILDER.put("openai", OpenAITranslator::new);
    }

    // ==================== 工厂方法 ====================

    /**
     * 注册翻译器构建器。
     */
    public static void registerBuilder(String type, Supplier<Translator> builder) {
        TRANSLATOR_BUILDER.put(type, builder);
        LOGGER.info("Registered translator builder: {}", type);
    }

    /**
     * 获取所有已注册的翻译器类型标识。
     */
    public static Set<String> getRegisteredTypes() {
        return Collections.unmodifiableSet(TRANSLATOR_BUILDER.keySet());
    }

    /**
     * 根据类型构建翻译器实例。
     */
    public static @Nullable Translator buildTranslator(String type) {
        Supplier<Translator> builder = TRANSLATOR_BUILDER.get(type);
        if (builder == null) return null;
        Translator translator = builder.get();
        translator.setType(type);
        return translator;
    }

    // ==================== 实例管理 ====================

    /**
     * 添加单个翻译器并重启令牌池。
     */
    public static void addTranslator(Translator translator) {
        addTranslator(translator, true);
    }

    /**
     * 添加单个翻译器，可选择是否重启令牌池。
     */
    public static void addTranslator(Translator translator, boolean reinitializePool) {
        translators.add(translator);
        LOGGER.info("Added translator: {} (configured={}, pool={})",
                translator.getName(), translator.isConfigured(), reinitializePool);
        if (reinitializePool) {
            TranslateService.reinitializePool();
        }
    }

    /**
     * 批量替换所有翻译器并重启令牌池。
     */
    public static void reinitialize(List<Translator> newTranslators) {
        LOGGER.info("Reinitializing translators: {} -> {}", translators.size(), newTranslators.size());
        translators.clear();
        translators.addAll(newTranslators);
        TranslateService.reinitializePool();
    }

    /**
     * 获取当前所有翻译器（只读）。
     */
    public static List<Translator> getTranslators() {
        return Collections.unmodifiableList(translators);
    }

    /**
     * 是否有可用的翻译器（已配置且已启用）。
     */
    public static boolean isAvailable() {
        for (Translator t : translators) {
            if (t.isConfigured() && t.isEnabled()) {
                return true;
            }
        }
        return false;
    }

    // ==================== 翻译辅助方法 ====================

    /**
     * 使用指定翻译器执行翻译，自动转换语言编码。
     */
    public static String translate(Translator translator, String text, String from, String to, String source) throws IOException {
        String targetFrom = LanguageParser.toTargetLang(translator.getLanguageType(), from);
        String targetTo = LanguageParser.toTargetLang(translator.getLanguageType(), to);
        String result = translator.translate(text, targetFrom, targetTo, source);
        LOGGER.info("[{}] {} -> {}: '{}' -> '{}'",
                translator.getName(), targetFrom, targetTo, text, result);
        return result;
    }

    /**
     * 使用指定翻译器执行OCR翻译。
     */
    public static ResRegion[] ocrtrans(Translator translator, byte[] img, String from, String to) throws IOException {
        String targetFrom = LanguageParser.toTargetLang(translator.getLanguageType(), from);
        String targetTo = LanguageParser.toTargetLang(translator.getLanguageType(), to);
        return translator.ocrtrans(img, targetFrom, targetTo);
    }
}
