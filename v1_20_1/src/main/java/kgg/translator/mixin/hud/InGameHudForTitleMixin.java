package kgg.translator.mixin.hud;

import kgg.translator.TranslateOptions;
import kgg.translator.TranslateService;
import kgg.translator.handler.TranslateHelper;
import kgg.translator.translator.Source;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(InGameHud.class)
public abstract class InGameHudForTitleMixin {
    
    @Unique
    private boolean isRenderingTitle = false;
    
    @Unique
    private boolean isRenderingSubtitle = false;
    
    @Unique
    private boolean isRenderingOverlay = false;

    /**
     * 拦截 title 的 getWidth 调用，设置标志位
     */
    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/font/TextRenderer;getWidth(Lnet/minecraft/text/StringVisitable;)I", ordinal = 1))
    public int getWidthTitle(TextRenderer textRenderer, StringVisitable text) {
        if (!TranslateOptions.autoTitle.getValue()) return textRenderer.getWidth(text);
        isRenderingTitle = true;
        String translated = TranslateService.translateImmediately(text.getString(), Source.TITLE, null);
        return textRenderer.getWidth(translated);
    }

    /**
     * 拦截 title 的 drawTextWithShadow 调用，翻译文本
     */
    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)I", ordinal = 1))
    public int drawTitleText(DrawContext context, TextRenderer textRenderer, Text text, int x, int y, int color) {
        isRenderingTitle = false;
        if (!TranslateOptions.autoTitle.getValue()) return context.drawTextWithShadow(textRenderer, text, x, y, color);
        Text translated = TranslateHelper.translateNoWait(text, Source.TITLE);
        return context.drawTextWithShadow(textRenderer, translated, x, y, color);
    }

    /**
     * 拦截 subtitle 的 getWidth 调用
     */
    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/font/TextRenderer;getWidth(Lnet/minecraft/text/StringVisitable;)I", ordinal = 2))
    public int getWidthSubtitle(TextRenderer textRenderer, StringVisitable text) {
        if (!TranslateOptions.autoTitle.getValue()) return textRenderer.getWidth(text);
        isRenderingSubtitle = true;
        String translated = TranslateService.translateImmediately(text.getString(), Source.TITLE, null);
        return textRenderer.getWidth(translated);
    }

    /**
     * 拦截 subtitle 的 drawTextWithShadow 调用
     */
    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)I", ordinal = 2))
    public int drawSubtitleText(DrawContext context, TextRenderer textRenderer, Text text, int x, int y, int color) {
        isRenderingSubtitle = false;
        if (!TranslateOptions.autoTitle.getValue()) return context.drawTextWithShadow(textRenderer, text, x, y, color);
        Text translated = TranslateHelper.translateNoWait(text, Source.TITLE);
        return context.drawTextWithShadow(textRenderer, translated, x, y, color);
    }

    /**
     * 拦截 overlay message 的 getWidth 调用
     */
    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/font/TextRenderer;getWidth(Lnet/minecraft/text/StringVisitable;)I"))
    public int getWidthOverlay(TextRenderer textRenderer, StringVisitable text) {
        if (!TranslateOptions.autoTitle.getValue()) return textRenderer.getWidth(text);
        isRenderingOverlay = true;
        Text translated = TranslateHelper.translateNoWait((Text) text, Source.TITLE);
        return textRenderer.getWidth(translated);
    }

    /**
     * 拦截 overlay message 的 drawTextWithShadow 调用
     */
    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)I"))
    public int drawOverlayText(DrawContext context, TextRenderer textRenderer, Text text, int x, int y, int color) {
        isRenderingOverlay = false;
        if (!TranslateOptions.autoTitle.getValue()) return context.drawTextWithShadow(textRenderer, text, x, y, color);
        Text translated = TranslateHelper.translateNoWait(text, Source.TITLE);
        return context.drawTextWithShadow(textRenderer, translated, x, y, color);
    }
}
