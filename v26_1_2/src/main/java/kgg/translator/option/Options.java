package kgg.translator.option;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

import static kgg.translator.option.OptionRegistry.*;

public class Options {
    public static void init() {}

    // 聊天栏
    public static final OptionInstance<Boolean> chatTip = registerBool("chat_tip", false);
    public static final OptionInstance<Boolean> autoChat = registerBool("auto_chat", false);
    // 界面
    public static final OptionInstance<Boolean> autoTooltip = registerBoolWithTooltip("auto_tooltip", false);
    public static final OptionInstance<Boolean> autoTitle = registerBool("auto_title", false);
    public static final OptionInstance<Boolean> autoScoreboard = registerBool("auto_scoreboard", false);
    public static final OptionInstance<Boolean> autoBossBar = registerBool("auto_boss_bar", false);
    // 世界
    public static final OptionInstance<Integer> distance = register("distance", new SimpleOption<>(
            "translator.option.distance",
            OptionInstance.constantTooltip(Component.translatable("translator.option.distance.desc")),
            (p ,v) -> {
                if (v == 100) {
                    return Component.translatable("options.value.max", p, v);
                }
                return Component.translatable("options.value.block", p, v);
            },
            new OptionInstance.ValidatingIntSliderCallbacks(0, 100, true),
            30,
            v-> {}
    ));

    public static boolean inRange(Vec3 pos) {
        if (distance.getValue() == 100) {
            return true;
        }
        return Minecraft.getInstance().cameraEntity.getPos().distanceTo(pos) <= distance.getValue();
    }

    public static final OptionInstance<Boolean> autoEntityName = registerBool("auto_entity_name", false);
    public static final OptionInstance<Boolean> autoPlayerName = registerBool("auto_player_name", false);
    public static final OptionInstance<Boolean> autoSign = registerBool("auto_sign", false);
    public static final OptionInstance<Boolean> signCombine = registerBoolWithTooltip("sign_combine", true);
}
