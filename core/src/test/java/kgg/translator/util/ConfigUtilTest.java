package kgg.translator.util;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ConfigUtilTest {

    @TempDir
    Path tempDir;

    @Test
    void testLoad() throws IOException {
        File file = tempDir.resolve("test.json").toFile();
        try (FileWriter writer = new FileWriter(file)) {
            writer.write("{\"key\":\"value\",\"number\":42}");
        }

        JsonObject loaded = ConfigUtil.load(file);

        assertEquals("value", loaded.get("key").getAsString());
        assertEquals(42, loaded.get("number").getAsInt());
    }

    @Test
    void testSave() throws IOException {
        File file = tempDir.resolve("output.json").toFile();
        JsonObject obj = new JsonObject();
        obj.addProperty("name", "translator");
        obj.addProperty("version", 1);

        ConfigUtil.save(file, obj);

        assertTrue(file.exists());
        // 重新加载验证
        JsonObject loaded = ConfigUtil.load(file);
        assertEquals("translator", loaded.get("name").getAsString());
        assertEquals(1, loaded.get("version").getAsInt());
    }

    @Test
    void testSaveAndLoadRoundTrip() throws IOException {
        File file = tempDir.resolve("roundtrip.json").toFile();
        JsonObject original = new JsonObject();
        original.addProperty("from", "auto");
        original.addProperty("to", "zh_cn");
        original.addProperty("format", "none");

        JsonObject nested = new JsonObject();
        nested.addProperty("enabled", true);
        original.add("options", nested);

        ConfigUtil.save(file, original);
        JsonObject loaded = ConfigUtil.load(file);

        assertEquals("auto", loaded.get("from").getAsString());
        assertEquals("zh_cn", loaded.get("to").getAsString());
        assertEquals("none", loaded.get("format").getAsString());
        assertTrue(loaded.getAsJsonObject("options").get("enabled").getAsBoolean());
    }

    @Test
    void testLoadNonExistentFile() {
        File file = tempDir.resolve("nonexistent.json").toFile();
        assertThrows(IOException.class, () -> ConfigUtil.load(file));
    }

    @Test
    void testSaveCreatesFile() throws IOException {
        File file = tempDir.resolve("new_file.json").toFile();
        assertFalse(file.exists());

        ConfigUtil.save(file, new JsonObject());

        assertTrue(file.exists());
    }

    @Test
    void testSaveEmptyObject() throws IOException {
        File file = tempDir.resolve("empty.json").toFile();
        ConfigUtil.save(file, new JsonObject());

        JsonObject loaded = ConfigUtil.load(file);
        assertTrue(loaded.entrySet().isEmpty());
    }

    @Test
    void testLoadInvalidJson() throws IOException {
        File file = tempDir.resolve("invalid.json").toFile();
        try (FileWriter writer = new FileWriter(file)) {
            writer.write("not valid json {{{");
        }

        assertThrows(Exception.class, () -> ConfigUtil.load(file));
    }
}
