package kgg.translator.handler;

import kgg.translator.TranslateService;
import kgg.translator.exception.TranslateException;
import kgg.translator.translator.Source;
import kgg.translator.util.TextUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.network.chat.Component;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;
import java.util.StringJoiner;
import java.util.concurrent.CompletableFuture;


public class TooltipHandler {
    private static final Logger LOGGER = LogManager.getLogger(TooltipHandler.class);
    public enum State {
        NONE,
        TRANSLATING,
        TRANSLATED
    }
    private static State state = State.NONE;
    private static FormattedCharSequence[] translatedOrderedText;
    public static final List<ClientTooltipComponent> TRANSLATING_TOOLTIP = List.of(ClientTooltipComponent.of(Component.literal("...").getVisualOrderText()));
    private static List<FormattedCharSequence> lastText;
    private static long time = 0;

    public static State getState() {
        return state;
    }

    public static void handle(GuiGraphics drawContext, List<Component> text, int mouseX, int mouseY, float delayTime) {
        if (!text.equals(lastText)) {  // 文本改变，重置状态
            resetState(text);
            return;
        }
        lastText = text;
        if (System.currentTimeMillis() > time + (int) (delayTime * 1000)) {  // 开始翻译
            if (state == State.NONE) {
                if (text.stream().filter(t -> TextUtil.isSystemText(t) || TranslateService.notTranslatable(t.getString())).count() == text.size()) {  // 全是系统文本，不用翻译
                    return;
                }
                startTranslation(text);
            }
        }
    }

    private static void resetState(List<Component> text) {
        time = System.currentTimeMillis();
        lastText = text;
        state = State.NONE;
    }

    private static void startTranslation(List<Component> texts) {
        // 拼接文本，一次翻译
        StringJoiner joiner = new StringJoiner("\n");
        texts.forEach(text -> joiner.add(TextUtil.getString(text)));
        String toBeTranslated = joiner.toString();

        state = State.TRANSLATING;
        TranslateService.translate(toBeTranslated, Source.TOOLTIP).whenComplete((result, throwable) -> {
            if (throwable != null) {
                result = "翻译失败";
            }
            String[] translatedLines = result.split("\n");
            translatedOrderedText =  new FormattedCharSequence[translatedLines.length];
            // 如果输入行数等于翻译行数，则复制样式，否则不复制
            if (translatedLines.length == texts.size()) {
                for (int i = 0; i < translatedLines.length; i++) {
                    translatedOrderedText[i] = TextUtil.toText(translatedLines[i], texts.get(i)).asOrderedText();
                }
            } else {
                for (int i = 0; i < translatedLines.length; i++) {
                    translatedOrderedText[i] = Component.literal(translatedLines[i]).getVisualOrderText();
                }
            }
            state = State.TRANSLATED;
        });

//        CompletableFuture.supplyAsync(() -> {
//            try {
//                return TranslateService.cachedTranslate(toBeTranslated, Source.TOOLTIP);
//            } catch (TranslateException e) {
//                throw new RuntimeException(e);
//            }
//        }).exceptionally(throwable -> {
//            LOGGER.error("Translation failed", throwable);
//            return "翻译失败";
//        }).thenAccept(translated -> {
//            if (translated.equals(toBeTranslated)) {
//                // 一模一样就不用翻译
//                needTranslate = false;
//                return;
//            }
//            // 拆开文本存放
//            String[] translatedLines = translated.split("\n");
//            if (translatedLines.length == 1 && texts.size() != 1) {  // 谁家翻译器不换行
//                translatedOrderedText = MinecraftClient.getInstance().textRenderer.wrapLines(Text.of(translated), 120).toArray(OrderedText[]::new);
//            } else {
//                translatedOrderedText =  new OrderedText[translatedLines.length];
//                for (int i = 0; i < translatedLines.length; i++) {
//                    translatedOrderedText[i] = TextUtil.toText(translatedLines[i], texts.get(i)).asOrderedText();
//                }
//            }
//            drawTranslateText = true;
//        });
    }

    public static FormattedCharSequence[] getTranslatedOrderedText() {
        return translatedOrderedText;
    }

    public record SidebarEntry(FormattedCharSequence name, FormattedCharSequence score, int scoreWidth) {
    }
}