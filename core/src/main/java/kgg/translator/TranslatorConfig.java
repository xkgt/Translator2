package kgg.translator;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import kgg.translator.parser.ChatFormatParser;
import kgg.translator.parser.LanguageParser;
import kgg.translator.translator.Translator;
import kgg.translator.util.ConfigUtil;
import org.apache.commons.io.IOUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 翻译器配置管理器。
 * 提供JSON配置的统一加载/保存入口，配置变更后自动重启翻译服务。
 */
public class TranslatorConfig {
    private static final File CONFIG_FILE = new File("config/translator/config.json");
    private static final Logger LOGGER = LogManager.getLogger(TranslatorConfig.class);

    public static String from = "auto";
    public static String to = "zh_cn";
    public static String format = "none";
    public static String prompt = "";

    // ==================== 配置加载入口 ====================

    /**
     * 从JSON字符串加载配置，自动重启翻译服务。
     */
    public static void loadConfig(String jsonString) {
        JsonObject config = (JsonObject) JsonParser.parseString(jsonString);
        loadConfig(config);
    }

    /**
     * 从文件加载配置，自动重启翻译服务。
     */
    public static void loadConfig(File file) throws IOException {
        if (!file.exists()) {
            LOGGER.warn("Config file not found: {}", file.getAbsolutePath());
            // 首次启动：写入默认配置
            ensureDefaults();
            return;
        }
        try (FileInputStream fis = new FileInputStream(file)) {
            String content = IOUtils.toString(fis, StandardCharsets.UTF_8);
            JsonObject config = (JsonObject) JsonParser.parseString(content);
            loadConfig(config);
        }
    }

    /**
     * 加载所有配置文件（language.json, chat-format.json, config.json）。
     * 用于mod初始化时调用。
     */
    public static void loadAllConfigs() {
        try {
            LanguageParser.clear();
            LanguageParser.load(readResourceFile("language.json"));
            ChatFormatParser.clear();
            ChatFormatParser.load(readResourceFile("chat-format.json"));
            prompt = readResourceFile("prompt.md");
            loadConfig(CONFIG_FILE);
        } catch (Exception e) {
            LOGGER.error("Failed to load config", e);
        }
    }

    // ==================== 核心加载逻辑 ====================

    private static void loadConfig(JsonObject config) {
        try {
            if (config.has("from")) {
                from = config.get("from").getAsString();
            }
            if (config.has("to")) {
                to = config.get("to").getAsString();
            }
            if (config.has("format")) {
                format = config.get("format").getAsString();
            }

            List<Translator> newTranslators = new ArrayList<>();
            if (config.has("translators")) {
                JsonArray translatorConfigs = config.getAsJsonArray("translators");
                for (JsonElement element : translatorConfigs) {
                    JsonObject translatorConfig = element.getAsJsonObject();
                    String type = translatorConfig.get("type").getAsString();
                    Translator translator = TranslatorManager.buildTranslator(type);
                    if (translator != null) {
                        translator.readConfig(translatorConfig);
                        newTranslators.add(translator);
                        LOGGER.info("Loaded translator: {}", translator);
                    } else {
                        LOGGER.warn("Unknown translator type: {}", type);
                    }
                }
            }

            TranslatorManager.reinitialize(newTranslators);
            if (newTranslators.isEmpty()) {
                // 无翻译器：补每种已注册类型的默认实例
                ensureDefaults();
            } else {
                LOGGER.info("Config loaded: from={}, to={}, translators={}",
                        from, to, newTranslators.size());
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load config", e);
        }
    }

    // ==================== 配置保存 ====================

    /**
     * 保存当前配置到文件。
     */
    public static void saveConfig() {
        JsonObject config = new JsonObject();
        config.addProperty("from", from);
        config.addProperty("to", to);
        config.addProperty("format", format);

        JsonArray translatorConfigs = new JsonArray();
        for (Translator translator : TranslatorManager.getTranslators()) {
            JsonObject obj = new JsonObject();
            String type = translator.getType();
            if (type != null) {
                obj.addProperty("type", type);
            }
            translator.writeConfig(obj);
            translatorConfigs.add(obj);
        }
        config.add("translators", translatorConfigs);

        try {
            ConfigUtil.save(CONFIG_FILE, config);
            LOGGER.info("Config saved: {} translator(s) to {}",
                    TranslatorManager.getTranslators().size(), CONFIG_FILE.getAbsolutePath());
        } catch (IOException e) {
            LOGGER.error("Failed to save config", e);
        }
    }

    // ==================== 辅助 ====================

    /** 确保每种已注册类型至少有一个翻译器，用于首次启动 */
    private static void ensureDefaults() {
        if (TranslatorManager.getTranslators().isEmpty()) {
            List<Translator> defaults = new ArrayList<>();
            for (String type : TranslatorManager.getRegisteredTypes()) {
                Translator t = TranslatorManager.buildTranslator(type);
                if (t != null) {
                    defaults.add(t);
                }
            }
            if (!defaults.isEmpty()) {
                TranslatorManager.reinitialize(defaults);
                saveConfig();
                LOGGER.info("Initialized with default translators: {}",
                        defaults.stream().map(Translator::getName).toList());
            }
        }
    }

    // ==================== 资源文件读写 ====================

    /**
     * 读取config/translator/目录下的文件。
     * 如果文件不存在，从内置资源中复制一份默认配置。
     */
    public static String readResourceFile(String name) {
        try {
            File file = new File("config/translator/" + name);
            if (!file.exists()) {
                try (InputStream in = TranslatorConfig.class.getClassLoader().getResourceAsStream(name)) {
                    if (in != null) {
                        file.getParentFile().mkdirs();
                        IOUtils.copy(in, new FileOutputStream(file));
                        LOGGER.info("Created default config: {}", name);
                    }
                }
            }
            try (FileInputStream fis = new FileInputStream(file)) {
                return IOUtils.toString(fis, StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to read resource: " + name, e);
        }
    }

    /**
     * 写入文件到config/translator/目录。
     */
    public static void writeFile(String name, String content) throws IOException {
        File file = new File("config/translator/" + name);
        file.getParentFile().mkdirs();
        IOUtils.write(content, new FileOutputStream(file), StandardCharsets.UTF_8);
    }
}
