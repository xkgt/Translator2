package kgg.translator.parser;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 解析聊天格式
 */
public class ChatFormatParser {
    public static final Map<String, Pattern> formatMap = new HashMap<>();

    public static void clear() {
        formatMap.clear();
    }

    public static void load(String json) {
        JsonObject object = JsonParser.parseString(json).getAsJsonObject();
        object.entrySet().forEach(entry -> {
            String key = entry.getKey();
            String value = entry.getValue().getAsString();
            formatMap.put(key, Pattern.compile(value));
        });
    }

    public static Set<String> listFormats() {
        return formatMap.keySet();
    }

    public static @Nullable String matchOrDefault(String format, String text) {
        if (!formatMap.containsKey(format)) {
            return text;
        }
        Pattern pattern = formatMap.get(format);
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group(1) : text;
    }
}