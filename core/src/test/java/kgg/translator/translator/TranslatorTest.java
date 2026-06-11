package kgg.translator.translator;

import com.google.gson.JsonObject;
import kgg.translator.exception.TranslateException;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class TranslatorTest {

    // ==================== BaiduTranslator ====================

    @Test
    void testBaiduTranslatorName() {
        BaiduTranslator baidu = new BaiduTranslator();
        assertEquals("百度翻译", baidu.getName());
    }

    @Test
    void testBaiduTranslatorSupportsOcr() {
        BaiduTranslator baidu = new BaiduTranslator();
        assertTrue(baidu.supportsOcr());
    }

    @Test
    void testBaiduTranslatorNotConfiguredByDefault() {
        BaiduTranslator baidu = new BaiduTranslator();
        assertFalse(baidu.isConfigured());
    }

    @Test
    void testBaiduTranslatorConfigured() {
        BaiduTranslator baidu = new BaiduTranslator();
        baidu.setAppId("testAppId");
        baidu.setAppKey("testAppKey");
        assertTrue(baidu.isConfigured());
    }

    @Test
    void testBaiduTranslatorQPS() {
        BaiduTranslator baidu = new BaiduTranslator();
        baidu.setQPS(5);
        assertEquals(5, baidu.getQPS());
    }

    @Test
    void testBaiduTranslatorGettersSetters() {
        BaiduTranslator baidu = new BaiduTranslator();
        baidu.setAppId("myId");
        baidu.setAppKey("myKey");
        assertEquals("myId", baidu.getAppId());
        assertEquals("myKey", baidu.getAppKey());
    }

    @Test
    void testBaiduTranslatorReadConfig() {
        BaiduTranslator baidu = new BaiduTranslator();
        JsonObject config = new JsonObject();
        config.addProperty("enabled", true);
        config.addProperty("appId", "testId");
        config.addProperty("appKey", "testKey");
        config.addProperty("qps", 3);

        baidu.readConfig(config);

        assertTrue(baidu.isEnabled());
        assertEquals("testId", baidu.getAppId());
        assertEquals("testKey", baidu.getAppKey());
        assertEquals(3, baidu.getQPS());
    }

    @Test
    void testBaiduTranslatorWriteConfig() {
        BaiduTranslator baidu = new BaiduTranslator();
        baidu.setAppId("myId");
        baidu.setAppKey("myKey");
        baidu.setQPS(5);
        baidu.setEnabled(false);

        JsonObject obj = new JsonObject();
        baidu.writeConfig(obj);

        assertFalse(obj.get("enabled").getAsBoolean());
        assertEquals("myId", obj.get("appId").getAsString());
        assertEquals("myKey", obj.get("appKey").getAsString());
        assertEquals(5, obj.get("qps").getAsInt());
    }

    @Test
    void testBaiduTranslatorConfigRoundTrip() {
        BaiduTranslator original = new BaiduTranslator();
        original.setAppId("roundTripId");
        original.setAppKey("roundTripKey");
        original.setQPS(7);
        original.setEnabled(true);

        JsonObject json = new JsonObject();
        original.writeConfig(json);

        BaiduTranslator restored = new BaiduTranslator();
        restored.readConfig(json);

        assertEquals(original.getAppId(), restored.getAppId());
        assertEquals(original.getAppKey(), restored.getAppKey());
        assertEquals(original.getQPS(), restored.getQPS());
        assertEquals(original.isEnabled(), restored.isEnabled());
    }

    // ==================== YouDaoTranslator ====================

    @Test
    void testYouDaoTranslatorName() {
        YouDaoTranslator youdao = new YouDaoTranslator();
        assertEquals("有道翻译", youdao.getName());
    }

    @Test
    void testYouDaoTranslatorSupportsOcr() {
        YouDaoTranslator youdao = new YouDaoTranslator();
        assertTrue(youdao.supportsOcr());
    }

    @Test
    void testYouDaoTranslatorNotConfiguredByDefault() {
        YouDaoTranslator youdao = new YouDaoTranslator();
        assertFalse(youdao.isConfigured());
    }

    @Test
    void testYouDaoTranslatorConfigured() {
        YouDaoTranslator youdao = new YouDaoTranslator();
        youdao.setAppId("testAppId");
        youdao.setAppKey("testAppKey");
        assertTrue(youdao.isConfigured());
    }

    @Test
    void testYouDaoTranslatorDefaultQPS() {
        YouDaoTranslator youdao = new YouDaoTranslator();
        assertEquals(10, youdao.getQPS());
    }

    @Test
    void testYouDaoTranslatorReadConfig() {
        YouDaoTranslator youdao = new YouDaoTranslator();
        JsonObject config = new JsonObject();
        config.addProperty("enabled", false);
        config.addProperty("appId", "ydId");
        config.addProperty("appKey", "ydKey");
        config.addProperty("qps", 8);

        youdao.readConfig(config);

        assertFalse(youdao.isEnabled());
        assertEquals("ydId", youdao.getAppId());
        assertEquals("ydKey", youdao.getAppKey());
        assertEquals(8, youdao.getQPS());
    }

    @Test
    void testYouDaoTranslatorWriteConfig() {
        YouDaoTranslator youdao = new YouDaoTranslator();
        youdao.setAppId("myYdId");
        youdao.setAppKey("myYdKey");
        youdao.setQPS(12);
        youdao.setEnabled(true);

        JsonObject obj = new JsonObject();
        youdao.writeConfig(obj);

        assertTrue(obj.get("enabled").getAsBoolean());
        assertEquals("myYdId", obj.get("appId").getAsString());
        assertEquals("myYdKey", obj.get("appKey").getAsString());
        assertEquals(12, obj.get("qps").getAsInt());
    }

    // ==================== OpenAITranslator ====================

    @Test
    void testOpenAITranslatorName() {
        OpenAITranslator openai = new OpenAITranslator();
        assertEquals("OpenAI", openai.getName());
    }

    @Test
    void testOpenAITranslatorLanguageType() {
        OpenAITranslator openai = new OpenAITranslator();
        assertEquals("OpenAI", openai.getLanguageType());
    }

    @Test
    void testOpenAITranslatorNotConfiguredByDefault() {
        OpenAITranslator openai = new OpenAITranslator();
        assertFalse(openai.isConfigured());
    }

    @Test
    void testOpenAITranslatorConfigured() {
        OpenAITranslator openai = new OpenAITranslator();
        openai.setApiKey("sk-test");
        openai.setModel("gpt-4");
        openai.setUrl("https://api.openai.com/v1/chat/completions");
        assertTrue(openai.isConfigured());
    }

    @Test
    void testOpenAITranslatorNotConfiguredPartial() {
        OpenAITranslator openai = new OpenAITranslator();
        openai.setApiKey("sk-test");
        // missing model and url
        assertFalse(openai.isConfigured());
    }

    @Test
    void testOpenAITranslatorQPS() {
        OpenAITranslator openai = new OpenAITranslator();
        assertEquals(4, openai.getQPS());
    }

    @Test
    void testOpenAITranslatorDoesNotSupportOcr() {
        OpenAITranslator openai = new OpenAITranslator();
        assertFalse(openai.supportsOcr());
    }

    @Test
    void testOpenAITranslatorReadConfig() {
        OpenAITranslator openai = new OpenAITranslator();
        JsonObject config = new JsonObject();
        config.addProperty("enabled", true);
        config.addProperty("model", "gpt-4o");
        config.addProperty("url", "https://api.openai.com/v1/chat/completions");
        config.addProperty("apiKey", "sk-test123");

        openai.readConfig(config);

        assertTrue(openai.isEnabled());
        assertEquals("gpt-4o", openai.getModel());
        assertEquals("https://api.openai.com/v1/chat/completions", openai.getUrl());
        assertEquals("sk-test123", openai.getApiKey());
    }

    @Test
    void testOpenAITranslatorWriteConfig() {
        OpenAITranslator openai = new OpenAITranslator();
        openai.setModel("gpt-3.5-turbo");
        openai.setUrl("https://api.example.com/v1/chat");
        openai.setApiKey("sk-key");
        openai.setEnabled(false);

        JsonObject obj = new JsonObject();
        openai.writeConfig(obj);

        assertFalse(obj.get("enabled").getAsBoolean());
        assertEquals("gpt-3.5-turbo", obj.get("model").getAsString());
        assertEquals("https://api.example.com/v1/chat", obj.get("url").getAsString());
        assertEquals("sk-key", obj.get("apiKey").getAsString());
    }

    @Test
    void testOpenAITranslatorConfigRoundTrip() {
        OpenAITranslator original = new OpenAITranslator();
        original.setModel("gpt-4o-mini");
        original.setUrl("https://my-api.com/v1");
        original.setApiKey("sk-round");
        original.setEnabled(true);

        JsonObject json = new JsonObject();
        original.writeConfig(json);

        OpenAITranslator restored = new OpenAITranslator();
        restored.readConfig(json);

        assertEquals(original.getModel(), restored.getModel());
        assertEquals(original.getUrl(), restored.getUrl());
        assertEquals(original.getApiKey(), restored.getApiKey());
        assertEquals(original.isEnabled(), restored.isEnabled());
    }

    // ==================== Translator 基类行为（通过子类验证）====================

    @Test
    void testTranslatorToString() {
        BaiduTranslator baidu = new BaiduTranslator();
        assertEquals("百度翻译", baidu.toString());
    }

    @Test
    void testTranslatorTypeField() {
        BaiduTranslator baidu = new BaiduTranslator();
        assertNull(baidu.getType());

        baidu.setType("baidu");
        assertEquals("baidu", baidu.getType());
    }

    @Test
    void testTranslatorDefaultLanguageType() {
        BaiduTranslator baidu = new BaiduTranslator();
        // BaiduTranslator 没有覆写 getLanguageType()，默认返回 getName()
        assertEquals("百度翻译", baidu.getLanguageType());
    }

    @Test
    void testTranslatorEnabledToggle() {
        BaiduTranslator baidu = new BaiduTranslator();
        assertTrue(baidu.isEnabled()); // 默认启用

        baidu.setEnabled(false);
        assertFalse(baidu.isEnabled());

        baidu.setEnabled(true);
        assertTrue(baidu.isEnabled());
    }

    @Test
    void testTranslatorDefaultQPS() {
        // 基类默认QPS为1，但子类可能覆写
        OpenAITranslator openai = new OpenAITranslator();
        assertEquals(4, openai.getQPS());
    }

    @Test
    void testTranslatorOcrDefaultThrows() {
        // OpenAI不支持OCR，调用ocrtrans应抛出异常
        OpenAITranslator openai = new OpenAITranslator();
        assertThrows(TranslateException.class, () ->
            openai.ocrtrans(new byte[]{}, "zh", "en")
        );
    }

    @Test
    void testBaiduIsConfiguredRequiresBothFields() {
        BaiduTranslator baidu = new BaiduTranslator();

        baidu.setAppId("id");
        assertFalse(baidu.isConfigured()); // 缺少appKey

        baidu.setAppId("");
        baidu.setAppKey("key");
        assertFalse(baidu.isConfigured()); // 缺少appId

        baidu.setAppId("id");
        baidu.setAppKey("key");
        assertTrue(baidu.isConfigured());
    }

    @Test
    void testYouDaoIsConfiguredRequiresBothFields() {
        YouDaoTranslator youdao = new YouDaoTranslator();

        youdao.setAppId("id");
        assertFalse(youdao.isConfigured());

        youdao.setAppId("");
        youdao.setAppKey("key");
        assertFalse(youdao.isConfigured());

        youdao.setAppId("id");
        youdao.setAppKey("key");
        assertTrue(youdao.isConfigured());
    }
}
