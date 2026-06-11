package kgg.translator;

import com.google.gson.JsonObject;
import kgg.translator.translator.BaiduTranslator;
import kgg.translator.translator.OpenAITranslator;
import kgg.translator.translator.Translator;
import kgg.translator.translator.YouDaoTranslator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TranslatorManagerTest {

    @BeforeEach
    void setUp() {
        // 清空翻译器列表
        TranslatorManager.reinitialize(List.of());
    }

    // ==================== 工厂方法 ====================

    @Test
    void testGetRegisteredTypes() {
        Set<String> types = TranslatorManager.getRegisteredTypes();
        assertTrue(types.contains("baidu"));
        assertTrue(types.contains("youdao"));
        assertTrue(types.contains("openai"));
    }

    @Test
    void testRegisterBuilder() {
        TranslatorManager.registerBuilder("custom", () -> new BaiduTranslator() {
            @Override
            public String getName() { return "自定义翻译"; }
        });

        assertTrue(TranslatorManager.getRegisteredTypes().contains("custom"));

        Translator t = TranslatorManager.buildTranslator("custom");
        assertNotNull(t);
        assertEquals("自定义翻译", t.getName());
    }

    @Test
    void testBuildTranslatorBaidu() {
        Translator t = TranslatorManager.buildTranslator("baidu");
        assertNotNull(t);
        assertInstanceOf(BaiduTranslator.class, t);
        assertEquals("baidu", t.getType());
    }

    @Test
    void testBuildTranslatorYoudao() {
        Translator t = TranslatorManager.buildTranslator("youdao");
        assertNotNull(t);
        assertInstanceOf(YouDaoTranslator.class, t);
        assertEquals("youdao", t.getType());
    }

    @Test
    void testBuildTranslatorOpenAI() {
        Translator t = TranslatorManager.buildTranslator("openai");
        assertNotNull(t);
        assertInstanceOf(OpenAITranslator.class, t);
        assertEquals("openai", t.getType());
    }

    @Test
    void testBuildTranslatorUnknown() {
        Translator t = TranslatorManager.buildTranslator("unknown_type");
        assertNull(t);
    }

    // ==================== 实例管理 ====================

    @Test
    void testAddTranslator() {
        BaiduTranslator baidu = new BaiduTranslator();
        baidu.setAppId("id");
        baidu.setAppKey("key");

        TranslatorManager.addTranslator(baidu);

        List<Translator> translators = TranslatorManager.getTranslators();
        assertEquals(1, translators.size());
        assertEquals("百度翻译", translators.get(0).getName());
    }

    @Test
    void testAddMultipleTranslators() {
        BaiduTranslator baidu = new BaiduTranslator();
        YouDaoTranslator youdao = new YouDaoTranslator();

        TranslatorManager.addTranslator(baidu, false);
        TranslatorManager.addTranslator(youdao, false);

        assertEquals(2, TranslatorManager.getTranslators().size());
    }

    @Test
    void testReinitialize() {
        BaiduTranslator baidu = new BaiduTranslator();
        TranslatorManager.addTranslator(baidu, false);
        assertEquals(1, TranslatorManager.getTranslators().size());

        YouDaoTranslator youdao = new YouDaoTranslator();
        OpenAITranslator openai = new OpenAITranslator();
        TranslatorManager.reinitialize(List.of(youdao, openai));

        assertEquals(2, TranslatorManager.getTranslators().size());
        assertEquals("有道翻译", TranslatorManager.getTranslators().get(0).getName());
        assertEquals("OpenAI", TranslatorManager.getTranslators().get(1).getName());
    }

    @Test
    void testReinitializeEmpty() {
        BaiduTranslator baidu = new BaiduTranslator();
        TranslatorManager.addTranslator(baidu, false);

        TranslatorManager.reinitialize(List.of());

        assertTrue(TranslatorManager.getTranslators().isEmpty());
    }

    @Test
    void testGetTranslatorsReturnsUnmodifiable() {
        BaiduTranslator baidu = new BaiduTranslator();
        TranslatorManager.addTranslator(baidu, false);

        List<Translator> translators = TranslatorManager.getTranslators();
        assertThrows(UnsupportedOperationException.class, () ->
            translators.add(new YouDaoTranslator())
        );
    }

    @Test
    void testGetRegisteredTypesReturnsUnmodifiable() {
        Set<String> types = TranslatorManager.getRegisteredTypes();
        assertThrows(UnsupportedOperationException.class, () ->
            types.add("hack")
        );
    }
}
