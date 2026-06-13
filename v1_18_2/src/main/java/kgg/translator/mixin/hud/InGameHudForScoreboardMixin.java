package kgg.translator.mixin.hud;

import kgg.translator.TranslateService;
import kgg.translator.handler.TranslateHelper;
import kgg.translator.CoreOptions;
import kgg.translator.translator.Source;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(InGameHud.class)
public abstract class InGameHudForScoreboardMixin {

    /**
     * 拦截计分板条目名 draw（ordinal=0），实时翻译条目名称。
     *
     * @return
     */
    @Redirect(method = "renderScoreboardSidebar(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/font/TextRenderer;draw(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/text/Text;FFI)I", ordinal = 0))
    private int translateEntryName(TextRenderer textRenderer, MatrixStack matrices, Text text, float x, float y, int color) {
        if (CoreOptions.INSTANCE.autoScoreboard) {
            text = TranslateHelper.translateNoWait(text, Source.SCOREBOARD);
        }
        textRenderer.draw(matrices, text, x, y, color);
        return color;
    }

    /**
     * 拦截计分板标题 draw（ordinal=1），实时翻译标题。
     *
     * @return
     */
    @Redirect(method = "renderScoreboardSidebar(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/font/TextRenderer;draw(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/text/Text;FFI)I", ordinal = 1))
    private int translateTitle(TextRenderer textRenderer, MatrixStack matrices, Text text, float x, float y, int color) {
        if (CoreOptions.INSTANCE.autoScoreboard) {
            text = TranslateHelper.translateNoWait(text, Source.SCOREBOARD);
        }
        textRenderer.draw(matrices, text, x, y, color);
        return color;
    }

    @Redirect(method = "renderScoreboardSidebar(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/font/TextRenderer;draw(Lnet/minecraft/client/util/math/MatrixStack;Ljava/lang/String;FFI)I"))
    private int translateS(TextRenderer textRenderer, MatrixStack matrices, String s, float x, float y, int color) {
        if (CoreOptions.INSTANCE.autoScoreboard) {
            s = TranslateService.translateImmediately(s, Source.SCOREBOARD, (t) -> {});
        }
        textRenderer.draw(matrices, s, x, y, color);
        return color;
    }
}
