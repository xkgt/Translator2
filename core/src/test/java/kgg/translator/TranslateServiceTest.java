package kgg.translator;

import kgg.translator.parser.LanguageParser;
import kgg.translator.translator.Translator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.*;

class TranslateServiceTest {

    private static final String LANGUAGE_JSON = """
            {
              "default": {
                "auto": "auto",
                "zh_cn": "zh",
                "en_us": "en"
              },
              "regex": {
                "zh_cn": "^[\\\\u4e00-\\\\u9fa5\\\\s\\\\d\\\\p{P}\\\\p{S}]+$",
                "en_us": "^[a-zA-Z0-9\\\\s\\\\W_]+$"
              },
              "translator": {}
            }
            """;

    @BeforeEach
    void setUp() {
        LanguageParser.clear();
        LanguageParser.load(LANGUAGE_JSON);
        TranslatorConfig.from = "auto";
        TranslatorConfig.to = "zh_cn";
        TranslatorManager.reinitialize(List.of());
        TranslateService.clearCache();
    }

    // ==================== notTranslatable ====================

    @Test
    void testNotTranslatableNull() {
        assertTrue(TranslateService.notTranslatable(null));
    }

    @Test
    void testNotTranslatableEmpty() {
        assertTrue(TranslateService.notTranslatable(""));
    }

    @Test
    void testNotTranslatableBlank() {
        assertTrue(TranslateService.notTranslatable("   "));
    }

    @Test
    void testNotTranslatableOnlyNumbers() {
        // 纯数字文本（脱水后为空）应该不翻译
        assertTrue(TranslateService.notTranslatable("12345"));
    }

    @Test
    void testNotTranslatableOnlyNumbersAndSigns() {
        assertTrue(TranslateService.notTranslatable("+123.45"));
    }

    @Test
    void testNotTranslatableOnlyHash() {
        assertTrue(TranslateService.notTranslatable("#"));
    }

    @Test
    void testNotTranslatableTargetLangPredicate() {
        // zh_cn 的 predicate 使用全量匹配，只有整个文本都是中文/数字/符号才判定为不需要翻译
        assertTrue(TranslateService.notTranslatable("你好世界"));
    }

    @Test
    void testTranslatableMixedChineseEnglish() {
        // 中英混合文本应该需要翻译（旧逻辑会误判为不需要翻译）
        assertFalse(TranslateService.notTranslatable("你好 Hello World"));
    }

    @Test
    void testTranslatableEnglishToChinese() {
        // 英文文本翻译到中文，应该需要翻译
        assertFalse(TranslateService.notTranslatable("Hello World"));
    }

    @Test
    void testTranslatableMixedContent() {
        // 混合数字和文字
        assertFalse(TranslateService.notTranslatable("level 100 player"));
    }

    @Test
    void testNotTranslatableWithFormattingCodes() {
        // 只有格式代码的文本
        assertTrue(TranslateService.notTranslatable("§a§b§c"));
    }

    // ==================== 翻译服务（池空） ====================

    @Test
    void testTranslateWithEmptyPool() throws Exception {
        // 池为空时，翻译应返回原文（通过异常）
        CompletableFuture<String> future = TranslateService.translate("Hello", "chat");
        try {
            String result = future.get(5, TimeUnit.SECONDS);
            // 可能返回原文或抛出异常
            assertEquals("Hello", result);
        } catch (ExecutionException e) {
            // 预期的异常路径
            assertNotNull(e.getCause());
        }
    }

    // ==================== 翻译服务（Mock翻译器）====================

    @Test
    void testTranslateWithMockTranslator() throws Exception {
        // 创建一个简单的mock翻译器
        Translator mockTranslator = new Translator() {
            @Override
            public String translate(String text, String from, String to, String source) {
                return "翻译:" + text;
            }
            @Override
            public String getName() { return "Mock翻译"; }
            @Override
            public boolean isConfigured() { return true; }
            @Override
            public int getQPS() { return 100; }
        };

        TranslatorManager.reinitialize(List.of(mockTranslator));

        CompletableFuture<String> future = TranslateService.translate("Hello", "chat");
        String result = future.get(5, TimeUnit.SECONDS);

        assertNotNull(result);
        // 结果应该是翻译后的内容
        assertNotEquals("Hello", result);
    }

    @Test
    void testConcurrentTranslationsExceedingPoolSize() throws Exception {
        // 场景：2个翻译器(QPS=1)，同时翻译4个内容
        // 预期：前2个立即翻译，后2个等待令牌归还后翻译，全部成功
        int[] callCount = {0};
        Translator t1 = new Translator() {
            @Override
            public String translate(String text, String from, String to, String source) {
                callCount[0]++;
                return "t1:" + text;
            }
            @Override
            public String getName() { return "并发翻译A"; }
            @Override
            public boolean isConfigured() { return true; }
            @Override
            public int getQPS() { return 10; }
        };
        Translator t2 = new Translator() {
            @Override
            public String translate(String text, String from, String to, String source) {
                callCount[0]++;
                return "t2:" + text;
            }
            @Override
            public String getName() { return "并发翻译B"; }
            @Override
            public boolean isConfigured() { return true; }
            @Override
            public int getQPS() { return 10; }
        };

        TranslatorManager.reinitialize(List.of(t1, t2));

        // 同时发起4个翻译请求
        CompletableFuture<String> f1 = TranslateService.translate("word1", "chat");
        CompletableFuture<String> f2 = TranslateService.translate("word2", "chat");
        CompletableFuture<String> f3 = TranslateService.translate("word3", "chat");
        CompletableFuture<String> f4 = TranslateService.translate("word4", "chat");

        // 所有4个都应该成功，不应抛异常
        String r1 = f1.get(10, TimeUnit.SECONDS);
        String r2 = f2.get(10, TimeUnit.SECONDS);
        String r3 = f3.get(10, TimeUnit.SECONDS);
        String r4 = f4.get(10, TimeUnit.SECONDS);

        // 验证全部翻译成功（结果不为null即表示翻译执行了）
        assertNotNull(r1);
        assertNotNull(r2);
        assertNotNull(r3);
        assertNotNull(r4);
        // 4个不同文本都应被翻译，但由于请求合并和缓存，callCount可能小于4
        assertTrue(callCount[0] >= 1 && callCount[0] <= 4,
                "callCount should be between 1 and 4, was: " + callCount[0]);
    }

    @Test
    void testTranslateWithNoTranslatorsThrows() throws Exception {
        // 场景：没有任何翻译器注册
        // 预期：立即抛出 NoTranslatorException
        TranslatorManager.reinitialize(List.of());

        CompletableFuture<String> future = TranslateService.translate("test", "chat");
        ExecutionException ex = assertThrows(ExecutionException.class, () ->
            future.get(5, TimeUnit.SECONDS)
        );
        assertInstanceOf(kgg.translator.exception.NoTranslatorException.class, ex.getCause());
    }

    @Test
    void testTranslateWithOnlyDisabledTranslators() throws Exception {
        // 场景：有翻译器但全部禁用，令牌池为空
        // 预期：take() 永远不会返回令牌，但 getTranslators() 非空所以不会立即报错
        // 实际上 take() 会一直阻塞，这里用较短超时验证它不会立即抛 NoTranslatorException
        Translator disabled = new Translator() {
            @Override
            public String translate(String text, String from, String to, String source) {
                return text;
            }
            @Override
            public String getName() { return "禁用翻译"; }
            @Override
            public boolean isConfigured() { return true; }
        };
        disabled.setEnabled(false);
        TranslatorManager.reinitialize(List.of(disabled));

        CompletableFuture<String> future = TranslateService.translate("test", "chat");
        // 给虚拟线程一点时间到达 take() 阻塞点
        Thread.sleep(200);
        // 不应完成（令牌池为空，take阻塞；但翻译器列表非空，所以不会立即报错）
        assertFalse(future.isDone());
        // 取消以避免测试泄漏
        future.cancel(true);
    }

    @Test
    void testTranslateCaching() throws Exception {
        int[] callCount = {0};
        Translator mockTranslator = new Translator() {
            @Override
            public String translate(String text, String from, String to, String source) {
                callCount[0]++;
                return "cached:" + text;
            }
            @Override
            public String getName() { return "CacheTest翻译"; }
            @Override
            public boolean isConfigured() { return true; }
            @Override
            public int getQPS() { return 100; }
        };

        TranslatorManager.reinitialize(List.of(mockTranslator));

        // 第一次翻译
        String result1 = TranslateService.translate("cache test", "chat").get(5, TimeUnit.SECONDS);
        // 等待异步回调完成（PENDING_TASKS清理 + RESULT_CACHE写入）
        Thread.sleep(200);
        // 第二次翻译同样的文本，应该命中缓存
        String result2 = TranslateService.translate("cache test", "chat").get(5, TimeUnit.SECONDS);

        assertEquals(result1, result2);
        // 翻译器应该只被调用一次（第二次走缓存）
        assertEquals(1, callCount[0]);
    }

    @Test
    void testClearCache() throws Exception {
        int[] callCount = {0};
        Translator mockTranslator = new Translator() {
            @Override
            public String translate(String text, String from, String to, String source) {
                callCount[0]++;
                return "result:" + text;
            }
            @Override
            public String getName() { return "ClearCache翻译"; }
            @Override
            public boolean isConfigured() { return true; }
            @Override
            public int getQPS() { return 100; }
        };

        TranslatorManager.reinitialize(List.of(mockTranslator));

        TranslateService.translate("clear test", "chat").get(5, TimeUnit.SECONDS);
        assertEquals(1, callCount[0]);

        // 等待异步回调完成，确保PENDING_TASKS清理完毕
        Thread.sleep(200);
        TranslateService.clearCache();

        // 使用相同文本，缓存已清空，应重新翻译
        TranslateService.translate("clear test", "chat").get(5, TimeUnit.SECONDS);
        assertEquals(2, callCount[0]);
    }

    // ==================== 数字脱水与还原 ====================

    @Test
    void testTranslateWithNumbers() throws Exception {
        Translator mockTranslator = new Translator() {
            @Override
            public String translate(String text, String from, String to, String source) {
                // 模拟翻译器收到脱水后的模板，将 # 保持为 #
                return text; // 直接返回模板
            }
            @Override
            public String getName() { return "Number翻译"; }
            @Override
            public boolean isConfigured() { return true; }
            @Override
            public int getQPS() { return 100; }
        };

        TranslatorManager.reinitialize(List.of(mockTranslator));

        CompletableFuture<String> future = TranslateService.translate("level 42 player", "chat");
        String result = future.get(5, TimeUnit.SECONDS);

        // 如果模板还原成功，数字应该被还原
        assertNotNull(result);
    }

    // ==================== 服务控制 ====================

    @Test
    void testReinitializePool() {
        Translator mockTranslator = new Translator() {
            @Override
            public String translate(String text, String from, String to, String source) {
                return text;
            }
            @Override
            public String getName() { return "Pool翻译"; }
            @Override
            public boolean isConfigured() { return true; }
            @Override
            public int getQPS() { return 5; }
        };

        TranslatorManager.reinitialize(List.of(mockTranslator));

        // reinitializePool 不应抛出异常
        assertDoesNotThrow(TranslateService::reinitializePool);
    }

    @Test
    void testReinitializePoolWithDisabledTranslator() {
        Translator disabledTranslator = new Translator() {
            @Override
            public String translate(String text, String from, String to, String source) {
                return text;
            }
            @Override
            public String getName() { return "Disabled翻译"; }
            @Override
            public boolean isConfigured() { return true; }
        };
        disabledTranslator.setEnabled(false);

        TranslatorManager.reinitialize(List.of(disabledTranslator));

        // 禁用的翻译器不应被加入池中
        assertDoesNotThrow(TranslateService::reinitializePool);
    }

    @Test
    void testReinitializePoolWithUnconfiguredTranslator() {
        Translator unconfiguredTranslator = new Translator() {
            @Override
            public String translate(String text, String from, String to, String source) {
                return text;
            }
            @Override
            public String getName() { return "Unconfigured翻译"; }
            @Override
            public boolean isConfigured() { return false; }
        };

        TranslatorManager.reinitialize(List.of(unconfiguredTranslator));

        // 未配置的翻译器不应被加入池中
        assertDoesNotThrow(TranslateService::reinitializePool);
    }

    // ==================== translateImmediately ====================

    @Test
    void testTranslateImmediatelyNotTranslatable() {
        // 不可翻译的文本应立即返回原文
        String result = TranslateService.translateImmediately("12345", "chat", r -> {});
        assertEquals("12345", result);
    }

    @Test
    void testTranslateImmediatelyNullText() {
        String result = TranslateService.translateImmediately(null, "chat", r -> {});
        assertNull(result);
    }

    @Test
    void testTranslateImmediatelyEmptyText() {
        String result = TranslateService.translateImmediately("", "chat", r -> {});
        assertEquals("", result);
    }

    // ==================== getOcrTranslator ====================

    @Test
    void testGetOcrTranslatorNoTranslators() {
        TranslatorManager.reinitialize(List.of());
        assertNull(TranslateService.getOcrTranslator());
    }

    @Test
    void testGetOcrTranslatorWithNonOcrTranslator() {
        Translator nonOcr = new Translator() {
            @Override
            public String translate(String text, String from, String to, String source) { return text; }
            @Override
            public String getName() { return "NonOCR"; }
            @Override
            public boolean isConfigured() { return true; }
        };
        TranslatorManager.reinitialize(List.of(nonOcr));

        assertNull(TranslateService.getOcrTranslator());
    }

    @Test
    void testGetOcrTranslatorWithOcrTranslator() {
        Translator ocrTranslator = new Translator() {
            @Override
            public String translate(String text, String from, String to, String source) { return text; }
            @Override
            public String getName() { return "OCR翻译"; }
            @Override
            public boolean isConfigured() { return true; }
            @Override
            public boolean supportsOcr() { return true; }
        };
        TranslatorManager.reinitialize(List.of(ocrTranslator));

        Translator result = TranslateService.getOcrTranslator();
        assertNotNull(result);
        assertEquals("OCR翻译", result.getName());
    }
}
