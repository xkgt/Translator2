package kgg.translator;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

/**
 * 翻译器选项数据（core纯数据层，无Minecraft依赖）。
 * v1_21_3的GameOption通过SimpleOption包装这里的数据。
 */
public class CoreOptions {
    private static final Gson GSON = new Gson();
    public static CoreOptions INSTANCE = new CoreOptions();

    // 聊天栏
    public boolean chatTip = false;
    public boolean autoChat = false;
    // 界面
    public boolean autoTooltip = false;
    public boolean autoTitle = false;
    public boolean autoScoreboard = false;
    public boolean autoBossBar = false;
    // 世界
    public int distance = 30;
    public boolean autoEntityName = false;
    public boolean autoPlayerName = false;
    public boolean autoSign = false;
    public boolean signCombine = true;

    public static void fromJson(JsonObject obj) {
        INSTANCE = GSON.fromJson(obj, CoreOptions.class);
    }

    public static JsonObject toJson() {
        return GSON.toJsonTree(INSTANCE).getAsJsonObject();
    }
}
