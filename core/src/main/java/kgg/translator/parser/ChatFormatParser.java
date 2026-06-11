package kgg.translator.parser;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 解析聊天格式
 */
public class ChatFormatParser {
    public static final Map<String, List<Pattern>> formatMap = new HashMap<>();

    public static void clear() {
        formatMap.clear();
    }

    public static void load(String json) {
        JsonObject object = JsonParser.parseString(json).getAsJsonObject();
        object.entrySet().forEach(entry -> {
            String key = entry.getKey();
            JsonArray arr = entry.getValue().getAsJsonArray();
            List<Pattern> patterns = new ArrayList<>();
            arr.forEach(e -> patterns.add(Pattern.compile(e.getAsString())));
            formatMap.put(key, patterns);
        });
    }

    public static Set<String> listFormats() {
        return formatMap.keySet();
    }

    public static @Nullable String matchOrDefault(String format, String text) {
        List<Pattern> patterns = formatMap.get(format);
        if (patterns == null) {
            return text;
        }
        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(text);
            if (matcher.find()) {
                return matcher.group(1);
            }
        }
        return text;
    }
}