package kgg.translator;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CoreOptionsTest {

    @BeforeEach
    void setUp() {
        CoreOptions.INSTANCE = new CoreOptions();
    }

    @Test
    void testDefaultValues() {
        CoreOptions opts = new CoreOptions();
        assertFalse(opts.chatTip);
        assertFalse(opts.autoChat);
        assertFalse(opts.autoTooltip);
        assertFalse(opts.autoTitle);
        assertFalse(opts.autoScoreboard);
        assertFalse(opts.autoBossBar);
        assertEquals(30, opts.distance);
        assertFalse(opts.autoEntityName);
        assertFalse(opts.autoPlayerName);
        assertFalse(opts.autoSign);
        assertTrue(opts.signCombine);
    }

    @Test
    void testToJson() {
        CoreOptions.INSTANCE.chatTip = true;
        CoreOptions.INSTANCE.distance = 50;
        CoreOptions.INSTANCE.signCombine = false;

        JsonObject json = CoreOptions.toJson();
        assertTrue(json.get("chatTip").getAsBoolean());
        assertEquals(50, json.get("distance").getAsInt());
        assertFalse(json.get("signCombine").getAsBoolean());
        assertFalse(json.get("autoChat").getAsBoolean());
    }

    @Test
    void testFromJson() {
        JsonObject json = new JsonObject();
        json.addProperty("chatTip", true);
        json.addProperty("autoChat", true);
        json.addProperty("autoTooltip", true);
        json.addProperty("autoTitle", true);
        json.addProperty("autoScoreboard", true);
        json.addProperty("autoBossBar", true);
        json.addProperty("distance", 100);
        json.addProperty("autoEntityName", true);
        json.addProperty("autoPlayerName", true);
        json.addProperty("autoSign", true);
        json.addProperty("signCombine", false);

        CoreOptions.fromJson(json);

        assertTrue(CoreOptions.INSTANCE.chatTip);
        assertTrue(CoreOptions.INSTANCE.autoChat);
        assertTrue(CoreOptions.INSTANCE.autoTooltip);
        assertTrue(CoreOptions.INSTANCE.autoTitle);
        assertTrue(CoreOptions.INSTANCE.autoScoreboard);
        assertTrue(CoreOptions.INSTANCE.autoBossBar);
        assertEquals(100, CoreOptions.INSTANCE.distance);
        assertTrue(CoreOptions.INSTANCE.autoEntityName);
        assertTrue(CoreOptions.INSTANCE.autoPlayerName);
        assertTrue(CoreOptions.INSTANCE.autoSign);
        assertFalse(CoreOptions.INSTANCE.signCombine);
    }

    @Test
    void testRoundTrip() {
        CoreOptions.INSTANCE.chatTip = true;
        CoreOptions.INSTANCE.autoChat = true;
        CoreOptions.INSTANCE.distance = 42;
        CoreOptions.INSTANCE.autoSign = true;
        CoreOptions.INSTANCE.signCombine = false;

        JsonObject json = CoreOptions.toJson();

        CoreOptions.INSTANCE = new CoreOptions();
        assertFalse(CoreOptions.INSTANCE.chatTip);

        CoreOptions.fromJson(json);

        assertTrue(CoreOptions.INSTANCE.chatTip);
        assertTrue(CoreOptions.INSTANCE.autoChat);
        assertEquals(42, CoreOptions.INSTANCE.distance);
        assertTrue(CoreOptions.INSTANCE.autoSign);
        assertFalse(CoreOptions.INSTANCE.signCombine);
    }

    @Test
    void testFromJsonPartial() {
        // 只设置部分字段，其他应为默认值（Gson反序列化行为）
        JsonObject json = new JsonObject();
        json.addProperty("distance", 99);

        CoreOptions.fromJson(json);

        assertEquals(99, CoreOptions.INSTANCE.distance);
        // Gson 反序列化时，未指定的 boolean 字段默认为 false
        assertFalse(CoreOptions.INSTANCE.chatTip);
    }

    @Test
    void testFromJsonReplacesInstance() {
        CoreOptions original = CoreOptions.INSTANCE;
        JsonObject json = new JsonObject();
        json.addProperty("distance", 1);

        CoreOptions.fromJson(json);

        assertNotSame(original, CoreOptions.INSTANCE);
    }
}
