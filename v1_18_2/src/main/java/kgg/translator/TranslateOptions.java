package kgg.translator;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CyclingOption;
import net.minecraft.client.option.DoubleOption;
import net.minecraft.client.option.Option;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.math.Vec3d;

/**
 * Minecraft选项桥接层（1.18.2）。
 * 将所有选项包装为 Option 子类，读取自 core CoreOptions，onChange 写回 core CoreOptions。
 */
public class TranslateOptions {
    public static void init() {}

    // ==================== 聊天栏 ====================

    public static final CyclingOption<Boolean> chatTip = CyclingOption.create(
            "translator.option.chat_tip",
            go -> CoreOptions.INSTANCE.chatTip,
            (go, opt, v) -> CoreOptions.INSTANCE.chatTip = v);

    public static final CyclingOption<Boolean> autoChat = CyclingOption.create(
            "translator.option.auto_chat",
            go -> CoreOptions.INSTANCE.autoChat,
            (go, opt, v) -> CoreOptions.INSTANCE.autoChat = v);

    // ==================== 界面 ====================

    public static final CyclingOption<Boolean> autoTooltip = CyclingOption.create(
            "translator.option.auto_tooltip",
            go -> CoreOptions.INSTANCE.autoTooltip,
            (go, opt, v) -> CoreOptions.INSTANCE.autoTooltip = v);

    public static final CyclingOption<Boolean> autoTitle = CyclingOption.create(
            "translator.option.auto_title",
            go -> CoreOptions.INSTANCE.autoTitle,
            (go, opt, v) -> CoreOptions.INSTANCE.autoTitle = v);

    public static final CyclingOption<Boolean> autoScoreboard = CyclingOption.create(
            "translator.option.auto_scoreboard",
            go -> CoreOptions.INSTANCE.autoScoreboard,
            (go, opt, v) -> CoreOptions.INSTANCE.autoScoreboard = v);

    public static final CyclingOption<Boolean> autoBossBar = CyclingOption.create(
            "translator.option.auto_boss_bar",
            go -> CoreOptions.INSTANCE.autoBossBar,
            (go, opt, v) -> CoreOptions.INSTANCE.autoBossBar = v);

    // ==================== 世界 ====================

    public static final DoubleOption distance = new DoubleOption(
            "translator.option.distance", 0.0, 100.0, 1.0f,
            go -> (double) CoreOptions.INSTANCE.distance,
            (go, v) -> CoreOptions.INSTANCE.distance = v.intValue(),
            (go, option) -> {
                int v = (int) option.get(go);
                if (v == 100) return new TranslatableText("options.value.max",
                        new TranslatableText("translator.option.distance"), v);
                return new TranslatableText("options.value.block",
                        new TranslatableText("translator.option.distance"), v);
            });

    public static boolean inRange(Vec3d pos) {
        if (CoreOptions.INSTANCE.distance == 100) return true;
        return MinecraftClient.getInstance().cameraEntity.getPos().distanceTo(pos) <= CoreOptions.INSTANCE.distance;
    }

    public static final CyclingOption<Boolean> autoEntityName = CyclingOption.create(
            "translator.option.auto_entity_name",
            go -> CoreOptions.INSTANCE.autoEntityName,
            (go, opt, v) -> CoreOptions.INSTANCE.autoEntityName = v);

    public static final CyclingOption<Boolean> autoPlayerName = CyclingOption.create(
            "translator.option.auto_player_name",
            go -> CoreOptions.INSTANCE.autoPlayerName,
            (go, opt, v) -> CoreOptions.INSTANCE.autoPlayerName = v);

    public static final CyclingOption<Boolean> autoSign = CyclingOption.create(
            "translator.option.auto_sign",
            go -> CoreOptions.INSTANCE.autoSign,
            (go, opt, v) -> CoreOptions.INSTANCE.autoSign = v);

    public static final CyclingOption<Boolean> signCombine = CyclingOption.create(
            "translator.option.sign_combine",
            go -> CoreOptions.INSTANCE.signCombine,
            (go, opt, v) -> CoreOptions.INSTANCE.signCombine = v);

    // ==================== 从配置文件同步 ====================

    /**
     * 在 loadAllConfigs() 之后调用。
     * 由于 1.18.2 的 Option getter/setter 直接绑定 CoreOptions.INSTANCE，
     * 无需额外同步，此方法保留为空以兼容调用方。
     */
    public static void applyConfig() {
        // getter 直接读取 CoreOptions.INSTANCE，无需同步
    }
}
