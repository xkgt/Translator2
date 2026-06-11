package kgg.translator;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

/**
 * Minecraft选项桥接层。
 * 将所有选项包装为 SimpleOption，读取自 core Options，onChange 写回 core Options。
 */
public class TranslateOptions {
    public static void init() {}

    // ==================== 聊天栏 ====================

    public static final SimpleOption<Boolean> chatTip = SimpleOption.ofBoolean(
            "translator.option.chat_tip", SimpleOption.emptyTooltip(),
            CoreOptions.INSTANCE.chatTip,
            v -> CoreOptions.INSTANCE.chatTip = v);
    public static final SimpleOption<Boolean> autoChat = SimpleOption.ofBoolean(
            "translator.option.auto_chat", SimpleOption.emptyTooltip(),
            CoreOptions.INSTANCE.autoChat,
            v -> CoreOptions.INSTANCE.autoChat = v);

    // ==================== 界面 ==================== .

    public static final SimpleOption<Boolean> autoTooltip = SimpleOption.ofBoolean(
            "translator.option.auto_tooltip",
            SimpleOption.constantTooltip(Text.translatable("translator.option.auto_tooltip.desc")),
            CoreOptions.INSTANCE.autoTooltip,
            v -> CoreOptions.INSTANCE.autoTooltip = v);
    public static final SimpleOption<Boolean> autoTitle = SimpleOption.ofBoolean(
            "translator.option.auto_title", SimpleOption.emptyTooltip(),
            CoreOptions.INSTANCE.autoTitle,
            v -> CoreOptions.INSTANCE.autoTitle = v);
    public static final SimpleOption<Boolean> autoScoreboard = SimpleOption.ofBoolean(
            "translator.option.auto_scoreboard", SimpleOption.emptyTooltip(),
            CoreOptions.INSTANCE.autoScoreboard,
            v -> CoreOptions.INSTANCE.autoScoreboard = v);
    public static final SimpleOption<Boolean> autoBossBar = SimpleOption.ofBoolean(
            "translator.option.auto_boss_bar", SimpleOption.emptyTooltip(),
            CoreOptions.INSTANCE.autoBossBar,
            v -> CoreOptions.INSTANCE.autoBossBar = v);

    // ==================== 世界 ====================

    public static final SimpleOption<Integer> distance = new SimpleOption<>(
            "translator.option.distance",
            SimpleOption.constantTooltip(Text.translatable("translator.option.distance.desc")),
            (p, v) -> {
                if (v == 100) return Text.translatable("options.value.max", p, v);
                return Text.translatable("options.value.block", p, v);
            },
            new SimpleOption.ValidatingIntSliderCallbacks(0, 100, true),
            CoreOptions.INSTANCE.distance,
            v -> CoreOptions.INSTANCE.distance = v);

    public static boolean inRange(Vec3d pos) {
        if (distance.getValue() == 100) return true;
        return MinecraftClient.getInstance().cameraEntity.getPos().distanceTo(pos) <= distance.getValue();
    }

    public static final SimpleOption<Boolean> autoEntityName = SimpleOption.ofBoolean(
            "translator.option.auto_entity_name", SimpleOption.emptyTooltip(),
            CoreOptions.INSTANCE.autoEntityName,
            v -> CoreOptions.INSTANCE.autoEntityName = v);
    public static final SimpleOption<Boolean> autoPlayerName = SimpleOption.ofBoolean(
            "translator.option.auto_player_name", SimpleOption.emptyTooltip(),
            CoreOptions.INSTANCE.autoPlayerName,
            v -> CoreOptions.INSTANCE.autoPlayerName = v);
    public static final SimpleOption<Boolean> autoSign = SimpleOption.ofBoolean(
            "translator.option.auto_sign", SimpleOption.emptyTooltip(),
            CoreOptions.INSTANCE.autoSign,
            v -> CoreOptions.INSTANCE.autoSign = v);
    public static final SimpleOption<Boolean> signCombine = SimpleOption.ofBoolean(
            "translator.option.sign_combine",
            SimpleOption.constantTooltip(Text.translatable("translator.option.sign_combine.desc")),
            CoreOptions.INSTANCE.signCombine,
            v -> CoreOptions.INSTANCE.signCombine = v);

    // ==================== 从配置文件同步 ====================

    /** 在 loadAllConfigs() 之后调用，将 core Options → SimpleOption */
    public static void applyConfig() {
        chatTip.setValue(CoreOptions.INSTANCE.chatTip);
        autoChat.setValue(CoreOptions.INSTANCE.autoChat);
        autoTooltip.setValue(CoreOptions.INSTANCE.autoTooltip);
        autoTitle.setValue(CoreOptions.INSTANCE.autoTitle);
        autoScoreboard.setValue(CoreOptions.INSTANCE.autoScoreboard);
        autoBossBar.setValue(CoreOptions.INSTANCE.autoBossBar);
        distance.setValue(CoreOptions.INSTANCE.distance);
        autoEntityName.setValue(CoreOptions.INSTANCE.autoEntityName);
        autoPlayerName.setValue(CoreOptions.INSTANCE.autoPlayerName);
        autoSign.setValue(CoreOptions.INSTANCE.autoSign);
        signCombine.setValue(CoreOptions.INSTANCE.signCombine);
    }
}
