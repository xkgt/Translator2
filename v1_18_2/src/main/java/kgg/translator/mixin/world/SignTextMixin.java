package kgg.translator.mixin.world;

import kgg.translator.CoreOptions;
import kgg.translator.handler.TranslateHelper;
import kgg.translator.handler.SignHelper;
import kgg.translator.translator.Source;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.SignEditScreen;
import net.minecraft.text.MutableText;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;
import java.util.function.Function;

@Mixin(SignBlockEntity.class)
public abstract class SignTextMixin {
    @Shadow @Nullable private OrderedText[] textsBeingEdited;
    @Shadow private boolean filterText;
    @Shadow public abstract Text getTextOnRow(int line, boolean filtered);

    @Unique
    private boolean autoSign = false;
    @Unique
    private boolean signCombine = false;
    @Unique
    private boolean updated = false;
    @Unique
    private boolean translate;

    /**
     * @author KGG_Xing_Kong
     * @reason 翻译
     * 按照原本的updateSign的逻辑，只有在文本发生变更时才更改textsBeingEdited
     */
    @Overwrite
    public OrderedText[] updateSign(boolean filterText, Function<Text, OrderedText> textOrderingFunction) {
        updateFlags();

        if (textsBeingEdited == null || filterText != this.filterText) {
            this.filterText = filterText;
            textsBeingEdited = new OrderedText[4];
            if (autoSign && !(MinecraftClient.getInstance().currentScreen instanceof SignEditScreen) && translate) {
                if (signCombine) {
                    handleCombinedTranslation();
                } else {
                    handleLineByLineTranslation();
                }
            } else {
                for (int i = 0; i < 4; ++i) {
                    Text message = getTextOnRow(i, filterText);
                    textsBeingEdited[i] = textOrderingFunction.apply(message);
                }
            }
        }
        return textsBeingEdited;
    }

    @Unique
    private void updateFlags() {
        if (autoSign != CoreOptions.INSTANCE.autoSign || signCombine != CoreOptions.INSTANCE.signCombine || translate != SignHelper.translate) {
            autoSign = CoreOptions.INSTANCE.autoSign;
            signCombine = CoreOptions.INSTANCE.signCombine;
            translate = SignHelper.translate;
            updated = true;
        }
        if (updated) {
            updated = false;
            textsBeingEdited = null;
        }
    }

    @Unique
    private void handleCombinedTranslation() {
        MutableText text = getTextOnRow(0, filterText).copy();
        for (int i = 1; i < 4; ++i) {
            text.append(getTextOnRow(i, filterText));
        }
        Text combinedMessage = TranslateHelper.translateNoWait(text, t -> updated = true, Source.SIGN);

        // 1.18.2 中标牌文字最大宽度约 90 像素
        List<OrderedText> list = MinecraftClient.getInstance().textRenderer.wrapLines(combinedMessage, 90);
        for (int i = 0; i < 4; ++i) {
            if (i < list.size()) {
                textsBeingEdited[i] = list.get(i);
            } else {
                textsBeingEdited[i] = OrderedText.empty();
            }
        }
    }

    @Unique
    private void handleLineByLineTranslation() {
        for (int i = 0; i < 4; ++i) {
            Text message = getTextOnRow(i, filterText);
            message = TranslateHelper.translateNoWait(message, t -> updated = true, Source.SIGN);
            textsBeingEdited[i] = message.asOrderedText();
        }
    }
}