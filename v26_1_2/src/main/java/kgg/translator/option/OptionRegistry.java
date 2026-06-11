package kgg.translator.option;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.OptionInstance;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;

public class OptionRegistry {
    private static final Gson gson = new Gson();
    public static final Map<String, OptionInstance<?>> options = new HashMap<>();

    public static <T> void readJsonElement(OptionInstance<T> option, JsonElement element) {
        Type type = new TypeToken<T>(){}.getType();
        Object value = gson.fromJson(element, type);

        if (value instanceof Double && option.getValue() instanceof Integer) {  // 不然会报错，无奈之举
            value = ((Double) value).intValue();
        }

        option.setValue((T) value);
    }

    public static JsonElement createJsonElement(OptionInstance<?> option) {
        return gson.toJsonTree(option.getValue());
    }

    public static <T> OptionInstance<T> register(String name, OptionInstance<T> option){
        options.put(name, option);
        return option;
    }

    public static OptionInstance<Boolean> registerBool(String name, boolean defaultValue) {
        return register(name, OptionInstance.ofBoolean(
                "translator.option." + name,
                OptionInstance.emptyTooltip(),
                defaultValue,
                v -> {}
        ));
    }

    public static OptionInstance<Integer> registerInt(String name, int defaultValue, int minValue, int maxValue) {
        return register(name, new SimpleOption<>(
                "translator.option."+name,
                OptionInstance.emptyTooltip(),
                (p ,v) -> Component.translatable("options.percent_value", p, v),
                new OptionInstance.ValidatingIntSliderCallbacks(minValue, maxValue, false),
                defaultValue,
                v-> {}
        ));
    }

    public static OptionInstance<Boolean> registerBoolWithTooltip(String name, boolean defaultValue) {
        return register(name, OptionInstance.ofBoolean(
                "translator.option." + name,
                OptionInstance.constantTooltip(Component.translatable("translator.option." + name + ".desc")),
                defaultValue,
                v -> {}
        ));
    }

    public static OptionInstance<Integer> registerIntWithTooltip(String name, int defaultValue, int minValue, int maxValue, String textTranslationKey) {
        return register(name, new SimpleOption<>(
                "translator.option."+name,
                OptionInstance.constantTooltip(Component.translatable("translator.option." + name + ".desc")),
                (p ,v) -> Component.translatable(textTranslationKey, p, v),
                new OptionInstance.ValidatingIntSliderCallbacks(minValue, maxValue, false),
                defaultValue,
                v-> {}
        ));
    }


}
