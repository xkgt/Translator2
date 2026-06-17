package kgg.translator.mixin.hud;

import kgg.translator.TranslateOptions;
import kgg.translator.handler.TranslateHelper;
import kgg.translator.translator.Source;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(InGameHud.class)
public abstract class InGameHudForTitleMixin {
    @ModifyArg(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/font/TextRenderer;getWidth(Lnet/minecraft/text/StringVisitable;)I"), index = 0)
    public StringVisitable getWidthTitle(StringVisitable text) {
        if (!TranslateOptions.autoTitle.getValue()) return text;
        return TranslateHelper.translateNoWait((Text) text, Source.TITLE);
    }

    @ModifyArg(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/font/TextRenderer;drawWithShadow(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/text/Text;FFI)I"), index = 1)
    public Text renderTitle(Text text) {
        if (!TranslateOptions.autoTitle.getValue()) return text;
        return TranslateHelper.translateNoWait(text, Source.TITLE);
    }
}
