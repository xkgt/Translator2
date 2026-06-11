package kgg.translator.mixin.world;

import kgg.translator.handler.TranslateHelper;
import kgg.translator.handler.SignHelper;
import kgg.translator.option.Options;
import kgg.translator.translator.Source;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;
import java.util.function.Function;

@Mixin(SignText.class)
public abstract class SignTextMixin {
    @Shadow @Nullable public FormattedCharSequence[] renderMessages;
    @Shadow private boolean renderMessagedFiltered;
    @Shadow public abstract SignText getMessage(int line, boolean filtered);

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
     * 按照原本的getOrderedMessages的逻辑，只有在文本发生变更时才更改orderedMessages
     */
    @Overwrite
    public FormattedCharSequence[] getRenderMessages(boolean filtered, Function<SignText, FormattedCharSequence> messageOrderer) {
        updateFlags();

        if (renderMessages == null || filtered!= this.renderMessagedFiltered) {
            this.renderMessagedFiltered = filtered;
            renderMessages = new OrderedText[4];
            if (autoSign && !(Minecraft.getInstance().currentScreen instanceof AbstractSignEditScreen) && translate) {
                if (signCombine) {
                    handleCombinedTranslation();
                } else {
                    handleLineByLineTranslation();
                }
            } else {
                for (int i = 0; i < 4; ++i) {
                    SignText message = getMessage(i, filtered);
                    renderMessages[i] = messageOrderer.apply(message);
                }
            }
        }
        return renderMessages;
    }

    @Unique
    private void updateFlags() {
        if (autoSign!= Options.autoSign.getValue() || signCombine!= Options.signCombine.getValue() || translate != SignHelper.translate) {
            autoSign = Options.autoSign.getValue();
            signCombine = Options.signCombine.getValue();
            translate = SignHelper.translate;
            updated = true;
        }
        if (updated) {
            updated = false;
            renderMessages = null;
        }
    }

    @Unique
    private void handleCombinedTranslation() {
        MutableComponent text = getMessage(0, renderMessagedFiltered).copy();
        for (int i = 1; i < 4; ++i) {
            text.append(getMessage(i, renderMessagedFiltered));
        }
        SignText combinedMessage = TranslateHelper.translateNoWait(text, t -> updated = true, Source.SIGN);

        List<FormattedCharSequence> list = Minecraft.getInstance().textRenderer.wrapLines(combinedMessage, SignHelper.lineWidth);
        for (int i = 0; i < 4; ++i) {
            if (i < list.size()) {
                renderMessages[i] = list.get(i);
            } else {
                renderMessages[i] = FormattedCharSequence.empty();
            }
        }
    }

    @Unique
    private void handleLineByLineTranslation() {
        for (int i = 0; i < 4; ++i) {
            SignText message = getMessage(i, renderMessagedFiltered);
            message = TranslateHelper.translateNoWait(message, t -> updated = true, Source.SIGN);
            renderMessages[i] = message.asOrderedText();
        }
    }
}