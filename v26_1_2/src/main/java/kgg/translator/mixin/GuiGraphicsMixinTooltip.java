package kgg.translator.mixin;

import kgg.translator.handler.TooltipHandler;
import kgg.translator.option.Options;
import kgg.translator.util.TextUtil;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector2ic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * 用于工具栏翻译
 */
@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsMixinTooltip {

    @Shadow protected abstract void renderTooltipInternal(Font textRenderer, List<ClientTooltipComponent> components, int x, int y, ClientTooltipPositioner positioner, @Nullable ResourceLocation texture);

    @Unique
    @Deprecated public abstract void draw(Runnable drawCallback);

    @Inject(method = "renderComponentTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/resources/ResourceLocation;)V", at = @At("HEAD"))
    public void drawTooltip(Font textRenderer, List<FormattedCharSequence> text, int x, int y, @Nullable ResourceLocation texture, CallbackInfo ci) {
        if (Options.autoTooltip.getValue()) {
            TooltipHandler.handle((GuiGraphics) (Object) this, text, x, y, 0.4f);
        }
    }

    @Inject(method = "renderTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/resources/ResourceLocation;)V", at = @At("HEAD"))
    public void drawOrderedTooltip(Font textRenderer, List<? extends FormattedCharSequence> text, int x, int y, @Nullable ResourceLocation texture, CallbackInfo ci) {
        if (Options.autoTooltip.getValue()) {
            TooltipHandler.handle((GuiGraphics) (Object) this, text.stream().map(TextUtil::getString).map(FormattedCharSequence::of).toList(), x, y, 0.4f);
        }
    }

    @Inject(method = "renderTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;II)V", at = @At("HEAD"))
    public void drawTooltip(Font textRenderer, List<FormattedCharSequence> text, ClientTooltipPositioner positioner, int x, int y, CallbackInfo ci) {
        if (Options.autoTooltip.getValue()) {
            TooltipHandler.handle((GuiGraphics) (Object) this, text.stream().map(TextUtil::getString).map(FormattedCharSequence::of).toList(), x, y, 0.4f);
        }
    }

    @Inject(method = "renderTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;IILnet/minecraft/resources/ResourceLocation;)V", at = @At("HEAD"))
    public void drawTooltip(Font textRenderer, List<FormattedCharSequence> text, Optional<TooltipComponent> data, int x, int y, ResourceLocation texture, CallbackInfo ci) {
        if (Options.autoTooltip.getValue()) {
            TooltipHandler.handle((GuiGraphics) (Object) this, text, x, y, 0.4f);
        }
    }

    @Unique
    private static Font textRenderer;
    @Unique
    private static ClientTooltipPositioner positioner;

    @Inject(method = "renderTooltipInternal(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/ResourceLocation;)V", at = @At("HEAD"))
    public void drawTooltip(Font textRenderer, List<ClientTooltipComponent> components, int x, int y, ClientTooltipPositioner positioner, @Nullable ResourceLocation texture, CallbackInfo ci) {
        GuiGraphicsMixinTooltip.textRenderer = textRenderer;
        GuiGraphicsMixinTooltip.positioner = positioner;
    }


    @Unique
    private boolean firstCall = true;  // 防止重复调用

    /**
     * 重定向 getPosition 以在原文 Tooltip 旁边显示翻译内容
     */
    @Redirect(method = "renderTooltipInternal(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/ResourceLocation;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;positionTooltip(IIIIII)Lorg/joml/Vector2ic;"))
    public Vector2ic redirectGetPosition(ClientTooltipPositioner instance, int screenWidth, int screenHeight, int x, int y, int width, int height) {
        // 原 Tooltip 的位置
        Vector2ic position = instance.getPosition(screenWidth, screenHeight, x, y, width, height);

        // 如果不需要翻译或非首次调用，或者不在handle后调用，直接返回原位置
        if (!firstCall || TooltipHandler.getState() == TooltipHandler.State.NONE) {
            return position;
        }

        // 获取翻译文本组件
        List<ClientTooltipComponent> components;
        if (TooltipHandler.getState() == TooltipHandler.State.TRANSLATING) {
            components = Arrays.stream(TooltipHandler.getTranslatedOrderedText())
                .map(ClientTooltipComponent::of)
                .toList();
        } else {
            components = TooltipHandler.TRANSLATING_TOOLTIP;
        }

        firstCall = false;

        try {
            // 计算翻译 Tooltip 尺寸
            int translatedWidth = 0;
            int translatedHeight = 0;
            for (ClientTooltipComponent comp : components) {
                int w = comp.getWidth(textRenderer);
                int h = comp.getHeight(textRenderer);
                translatedWidth = Math.max(translatedWidth, w);
                translatedHeight += h;
            }

            // 尝试放置的位置
            int newX;
            int newY;

            // 优先尝试右侧
            if (position.x() + width + translatedWidth + 12 <= screenWidth) {
                newX = position.x() + width + 1;
                newY = position.y();
            }
            // 其次尝试左侧
            else if (position.x() - translatedWidth - 12 >= 0) {
                newX = position.x() - translatedWidth - 12;
                newY = position.y();
            }
            // 再尝试下方
            else if (position.y() + height + translatedHeight + 5 <= screenHeight) {
                newX = position.x();
                newY = position.y() + height + 5;
            }
            // 最后尝试上方
            else if (position.y() - translatedHeight - 5 >= 0) {
                newX = position.x();
                newY = position.y() - translatedHeight - 5;
            }
            // 实在没空间就随便放一个地方，优先下方
            else {
                newX = position.x();
                newY = Math.min(position.y() + height + 5, screenHeight - translatedHeight - 10);
            }

            // 绘制裁译文 Tooltip
            renderTooltipInternal(textRenderer, components, newX, newY, positioner, null);

            // 返回原文 Tooltip 的位置
            return position;
        } finally {
            firstCall = true;
        }
    }
}
