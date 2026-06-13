package kgg.translator.mixin;

import kgg.translator.handler.TooltipHandler;
import kgg.translator.CoreOptions;
import kgg.translator.util.TextUtil;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.TooltipComponent;
import net.minecraft.client.item.TooltipData;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * 用于工具栏翻译（1.18.2 Screen 适配版）
 * <p>
 * 通过 @Inject 拦截 Screen 的各个 renderTooltip 入口触发翻译状态机，
 * 通过 @ModifyVariable 修改 renderTooltipFromComponents 的组件列表，
 * 将翻译组件追加到原文组件后面，让原版定位逻辑自动处理合并后的尺寸。
 */
@Mixin(Screen.class)
public abstract class DrawContextMixinTooltip {

    @Shadow protected TextRenderer textRenderer;

    @Unique
    private static MatrixStack translator$matrices;

    /**
     * 拦截 renderTooltip(MatrixStack, List<Text>, Optional<TooltipData>, int, int)
     */
    @Inject(method = "renderTooltip(Lnet/minecraft/client/util/math/MatrixStack;Ljava/util/List;Ljava/util/Optional;II)V", at = @At("HEAD"))
    public void renderTooltip(MatrixStack matrices, List<Text> lines, Optional<TooltipData> data, int x, int y, CallbackInfo ci) {
        if (CoreOptions.INSTANCE.autoTooltip) {
            translator$matrices = matrices;
            TooltipHandler.handle(matrices, lines, x, y, 0.4f);
        }
    }

    /**
     * 拦截 renderTooltip(MatrixStack, List<Text>, int, int)
     */
    @Inject(method = "renderTooltip(Lnet/minecraft/client/util/math/MatrixStack;Ljava/util/List;II)V", at = @At("HEAD"))
    public void renderTooltipLines(MatrixStack matrices, List<Text> lines, int x, int y, CallbackInfo ci) {
        if (CoreOptions.INSTANCE.autoTooltip) {
            translator$matrices = matrices;
            TooltipHandler.handle(matrices, lines, x, y, 0.4f);
        }
    }

    /**
     * 拦截 renderOrderedTooltip(MatrixStack, List<? extends OrderedText>, int, int)
     */
    @Inject(method = "renderOrderedTooltip(Lnet/minecraft/client/util/math/MatrixStack;Ljava/util/List;II)V", at = @At("HEAD"))
    public void renderOrderedTooltip(MatrixStack matrices, List<? extends OrderedText> lines, int x, int y, CallbackInfo ci) {
        if (CoreOptions.INSTANCE.autoTooltip) {
            translator$matrices = matrices;
            List<Text> textList = new ArrayList<>();
            for (OrderedText ot : lines) {
                textList.add(new LiteralText(TextUtil.getString(ot)));
            }
            TooltipHandler.handle(matrices, textList, x, y, 0.4f);
        }
    }

    /**
     * 修改 renderTooltipFromComponents 的组件列表，追加翻译 Tooltip
     */
    @ModifyVariable(method = "renderTooltipFromComponents", at = @At("HEAD"), ordinal = 0)
    private List<TooltipComponent> modifyTooltipComponents(List<TooltipComponent> components) {
        if (!CoreOptions.INSTANCE.autoTooltip) return components;

        TooltipHandler.State state = TooltipHandler.getState();
        if (state == TooltipHandler.State.NONE) return components;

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

        return Stream.concat(components.stream(), translatedComponents.stream())
                .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
    }
}
