package kgg.translator.mixin.hud;

import kgg.translator.handler.TranslateHelper;
import kgg.translator.TranslateOptions;
import kgg.translator.translator.Source;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(InGameHud.class)
public abstract class InGameHudForScoreboardMixin {

    /**
     * 拦截计分板条目名 drawText（ordinal=0），实时翻译条目名称。
     */
    @Redirect(method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIIZ)I", ordinal = 0))
    private int translateEntryName(DrawContext context, TextRenderer textRenderer, Text text, int x, int y, int color, boolean shadow) {
        if (TranslateOptions.autoScoreboard.getValue()) {
            text = TranslateHelper.translateNoWait(text, Source.SCOREBOARD);
        }
        return context.drawText(textRenderer, text, x, y, color, shadow);
    }

    /**
     * 拦截计分板标题 drawText（ordinal=1），实时翻译标题。
     */
    @Redirect(method = "renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIIZ)I", ordinal = 1))
    private int translateTitle(DrawContext context, TextRenderer textRenderer, Text text, int x, int y, int color, boolean shadow) {
        if (TranslateOptions.autoScoreboard.getValue()) {
            text = TranslateHelper.translateNoWait(text, Source.SCOREBOARD);
        }
        return context.drawText(textRenderer, text, x, y, color, shadow);
    }
}
