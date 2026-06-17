package kgg.translator.mixin;

import kgg.translator.handler.TooltipHandler;
import kgg.translator.TranslateOptions;
import kgg.translator.util.TextUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.tooltip.TooltipComponent;
import net.minecraft.client.gui.tooltip.TooltipPositioner;
import net.minecraft.client.item.TooltipData;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 用于工具栏翻译（1.20.1 DrawContext 适配版）
 * 
 * 通过 @Inject 拦截 DrawContext 的各个 drawTooltip 入口触发翻译状态机。
 * 1.20.1 没有 drawTooltipFromComponents 方法，所以不追加翻译组件。
 */
@Mixin(DrawContext.class)
public abstract class DrawContextMixinTooltip {

    @Unique
    private static DrawContext translator$context;

    /**
     * 拦截 drawTooltip(TextRenderer, List<Text>, Optional<TooltipData>, int, int)
     */
    @Inject(method = "drawTooltip(Lnet/minecraft/client/font/TextRenderer;Ljava/util/List;Ljava/util/Optional;II)V", at = @At("HEAD"))
    public void drawTooltip(TextRenderer textRenderer, List<Text> lines, Optional<TooltipData> data, int x, int y, CallbackInfo ci) {
        if (TranslateOptions.autoTooltip.getValue()) {
            translator$context = (DrawContext) (Object) this;
            TooltipHandler.handle(translator$context.getMatrices(), lines, x, y, 0.4f);
        }
    }

    /**
     * 拦截 drawTooltip(TextRenderer, List<Text>, int, int)
     */
    @Inject(method = "drawTooltip(Lnet/minecraft/client/font/TextRenderer;Ljava/util/List;II)V", at = @At("HEAD"))
    public void drawTooltipLines(TextRenderer textRenderer, List<Text> lines, int x, int y, CallbackInfo ci) {
        if (TranslateOptions.autoTooltip.getValue()) {
            translator$context = (DrawContext) (Object) this;
            TooltipHandler.handle(translator$context.getMatrices(), lines, x, y, 0.4f);
        }
    }

    /**
     * 拦截 drawOrderedTooltip(TextRenderer, List<? extends OrderedText>, int, int)
     */
    @Inject(method = "drawOrderedTooltip(Lnet/minecraft/client/font/TextRenderer;Ljava/util/List;II)V", at = @At("HEAD"))
    public void drawOrderedTooltip(TextRenderer textRenderer, List<? extends OrderedText> lines, int x, int y, CallbackInfo ci) {
        if (TranslateOptions.autoTooltip.getValue()) {
            translator$context = (DrawContext) (Object) this;
            List<Text> textList = new ArrayList<>();
            for (OrderedText ot : lines) {
                textList.add(Text.literal(TextUtil.getString(ot)));
            }
            TooltipHandler.handle(translator$context.getMatrices(), textList, x, y, 0.4f);
        }
    }

    /**
     * 拦截私有 drawTooltip(TextRenderer, List<TooltipComponent>, int, int, TooltipPositioner)
     * 通过拦截这个最终渲染方法，在渲染前追加翻译组件
     */
    @Inject(method = "drawTooltip(Lnet/minecraft/client/font/TextRenderer;Ljava/util/List;IILnet/minecraft/client/gui/tooltip/TooltipPositioner;)V", at = @At("HEAD"))
    public void drawTooltipComponents(TextRenderer textRenderer, List<TooltipComponent> components, int x, int y, TooltipPositioner positioner, CallbackInfo ci) {
        if (!TranslateOptions.autoTooltip.getValue()) return;

        TooltipHandler.State state = TooltipHandler.getState();
        if (state == TooltipHandler.State.NONE) return;

        // 获取翻译后的组件
        List<TooltipComponent> translatedComponents;
        OrderedText[] translated = TooltipHandler.getTranslatedOrderedText();
        if (state == TooltipHandler.State.TRANSLATED && translated != null) {
            translatedComponents = new ArrayList<>();
            for (OrderedText ot : translated) {
                translatedComponents.add(TooltipComponent.of(ot));
            }
        } else {
            translatedComponents = TooltipHandler.TRANSLATING_TOOLTIP;
        }

        // 追加翻译组件到原列表
        components.addAll(translatedComponents);
    }
}
