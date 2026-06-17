package kgg.translator.mixin.hud;

import kgg.translator.handler.TranslateHelper;
import kgg.translator.TranslateOptions;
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
     */
    @Redirect(method = "renderScoreboardSidebar",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/font/TextRenderer;draw(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/text/Text;FFI)I", ordinal = 0))
    private int translateEntryName(TextRenderer textRenderer, MatrixStack matrices, Text text, float x, float y, int color) {
        if (TranslateOptions.autoScoreboard.getValue()) {
            text = TranslateHelper.translateNoWait(text, Source.SCOREBOARD);
        }
        return textRenderer.draw(matrices, text, x, y, color);
    }

    /**
     * 拦截计分板标题 draw（ordinal=1），实时翻译标题。
     */
    @Redirect(method = "renderScoreboardSidebar",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/font/TextRenderer;draw(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/text/Text;FFI)I", ordinal = 1))
    private int translateTitle(TextRenderer textRenderer, MatrixStack matrices, Text text, float x, float y, int color) {
        if (TranslateOptions.autoScoreboard.getValue()) {
            text = TranslateHelper.translateNoWait(text, Source.SCOREBOARD);
        }
        return textRenderer.draw(matrices, text, x, y, color);
    }
}
