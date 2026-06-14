package kgg.translator.parser;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

class LanguageParserTest {

    private static final String TEST_JSON = "{\n" +
            "  \"default\": {\n" +
            "    \"auto\": \"auto\",\n" +
            "    \"zh_cn\": \"zh\",\n" +
            "    \"en_us\": \"en\",\n" +
            "    \"jp\": \"jp\",\n" +
            "    \"kr\": \"kor\",\n" +
            "    \"fr\": \"fra\",\n" +
            "    \"de\": \"de\",\n" +
            "    \"ru\": \"ru\",\n" +
            "    \"pt\": \"pt\"\n" +
            "  },\n" +
            "  \"regex\": {\n" +
            "    \"zh_cn\": \"^[\\u4e00-\\u9fa5\\\\s\\\\d\\\\p{P}\\\\p{S}]+$\",\n" +
            "    \"en_us\": \"^[a-zA-Z0-9\\\\s\\\\W_]+$\"\n" +
            "  },\n" +
            "  \"translator\": {\n" +
            "    \"百度翻译\": {},\n" +
            "    \"有道翻译\": {\n" +
            "      \"auto\": \"auto\",\n" +
            "      \"zh_cn\": \"zh-CHS\",\n" +
            "      \"en_us\": \"en\"\n" +
            "    }\n" +
            "  }\n" +
            "}";

    @BeforeEach
    void setUp() {
        LanguageParser.clear();
    }

    @Test
    void testClear() {
        LanguageParser.load(TEST_JSON);
        assertFalse(LanguageParser.defaultMap.isEmpty());
        assertFalse(LanguageParser.predicateMap.isEmpty());
        assertFalse(LanguageParser.translatorMap.isEmpty());

        LanguageParser.clear();

        assertTrue(LanguageParser.defaultMap.isEmpty());
        assertTrue(LanguageParser.predicateMap.isEmpty());
        assertTrue(LanguageParser.translatorMap.isEmpty());
    }

    @Test
    void testLoadDefaultMap() {
        LanguageParser.load(TEST_JSON);

        assertEquals("auto", LanguageParser.defaultMap.get("auto"));
        assertEquals("zh", LanguageParser.defaultMap.get("zh_cn"));
        assertEquals("en", LanguageParser.defaultMap.get("en_us"));
        assertEquals("jp", LanguageParser.defaultMap.get("jp"));
        assertEquals("kor", LanguageParser.defaultMap.get("kr"));
        assertEquals("fra", LanguageParser.defaultMap.get("fr"));
        assertEquals("de", LanguageParser.defaultMap.get("de"));
        assertEquals("ru", LanguageParser.defaultMap.get("ru"));
        assertEquals("pt", LanguageParser.defaultMap.get("pt"));
    }

    @Test
    void testLoadRegexPredicates() {
        LanguageParser.load(TEST_JSON);

        Predicate<String> zhPredicate = LanguageParser.getPredicate("zh_cn");
        assertNotNull(zhPredicate);
        assertTrue(zhPredicate.test("你好世界"));       // 纯中文 → 匹配
        assertTrue(zhPredicate.test("你好！123"));      // 中文+标点+数字 → 匹配
        assertFalse(zhPredicate.test("hello world"));  // 纯英文 → 不匹配
        assertFalse(zhPredicate.test("你好 Hello"));   // 中英混合 → 不匹配（含拉丁字母）

        Predicate<String> enPredicate = LanguageParser.getPredicate("en_us");
        assertNotNull(enPredicate);
        assertTrue(enPredicate.test("hello world"));
        // 注意：en_us正则包含\\W（非单词字符），它也匹配中文等非ASCII字符
        // 所以中文文本也会匹配，这是正则本身的特性
        assertTrue(enPredicate.test("你好世界"));
    }

    @Test
    void testLoadTranslatorMap() {
        LanguageParser.load(TEST_JSON);

        assertTrue(LanguageParser.translatorMap.containsKey("百度翻译"));
        assertTrue(LanguageParser.translatorMap.containsKey("有道翻译"));

        var youdaoMap = LanguageParser.translatorMap.get("有道翻译");
        assertEquals("auto", youdaoMap.get("auto"));
        assertEquals("zh-CHS", youdaoMap.get("zh_cn"));
        assertEquals("en", youdaoMap.get("en_us"));

        var baiduMap = LanguageParser.translatorMap.get("百度翻译");
        assertTrue(baiduMap.isEmpty());
    }

    @Test
    void testGetSupportLanguages() {
        LanguageParser.load(TEST_JSON);

        Set<String> langs = LanguageParser.getSupportLanguages();
        assertTrue(langs.contains("auto"));
        assertTrue(langs.contains("zh_cn"));
        assertTrue(langs.contains("en_us"));
        assertTrue(langs.contains("jp"));
        assertTrue(langs.contains("kr"));
    }

    @Test
    void testToTargetLangDefault() {
        LanguageParser.load(TEST_JSON);

        // 使用没有自定义映射的翻译器，应使用defaultMap
        assertEquals("zh", LanguageParser.toTargetLang("Google翻译", "zh_cn"));
        assertEquals("en", LanguageParser.toTargetLang("Google翻译", "en_us"));
        assertEquals("auto", LanguageParser.toTargetLang("Google翻译", "auto"));
    }

    @Test
    void testToTargetLangWithTranslatorOverride() {
        LanguageParser.load(TEST_JSON);

        // 有道翻译有自定义映射
        assertEquals("zh-CHS", LanguageParser.toTargetLang("有道翻译", "zh_cn"));
        assertEquals("en", LanguageParser.toTargetLang("有道翻译", "en_us"));
        assertEquals("auto", LanguageParser.toTargetLang("有道翻译", "auto"));
    }

    @Test
    void testToTargetLangUnknown() {
        LanguageParser.load(TEST_JSON);

        // 无映射时返回原值
        assertEquals("unknown_lang", LanguageParser.toTargetLang("Google翻译", "unknown_lang"));
    }

    @Test
    void testGetPredicateUnknown() {
        LanguageParser.load(TEST_JSON);

        Predicate<String> predicate = LanguageParser.getPredicate("unknown");
        assertNotNull(predicate);
        // 未知语言的predicate始终返回false
        assertFalse(predicate.test("hello"));
        assertFalse(predicate.test("你好"));
    }

    @Test
    void testSetPredicate() {
        LanguageParser.setPredicate("test_lang", s -> s.contains("test"));

        Predicate<String> predicate = LanguageParser.getPredicate("test_lang");
        assertTrue(predicate.test("this is a test"));
        assertFalse(predicate.test("hello world"));
    }

    @Test
    void testToTargetLangBaiduWithEmptyOverride() {
        LanguageParser.load(TEST_JSON);

        // 百度翻译的translator映射为空，所以应该回退到defaultMap
        assertEquals("zh", LanguageParser.toTargetLang("百度翻译", "zh_cn"));
        assertEquals("en", LanguageParser.toTargetLang("百度翻译", "en_us"));
    }
}
