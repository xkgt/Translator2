package kgg.translator.handler;

import kgg.translator.TranslateService;
import kgg.translator.translator.Source;
import kgg.translator.util.TextUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.tooltip.TooltipComponent;
import net.minecraft.text.LiteralText;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

import java.util.List;
import java.util.StringJoiner;


public class TooltipHandler {
    public enum State {
        NONE,
        TRANSLATING,
        TRANSLATED
    }
    private static State state = State.NONE;
    private static OrderedText[] translatedOrderedText;
    public static final List<TooltipComponent> TRANSLATING_TOOLTIP = List.of(TooltipComponent.of(new LiteralText("...").asOrderedText()));
    private static String lastTextStr;
    private static long time = 0;

    public static State getState() {
        return state;
    }

    public static void handle(MatrixStack matrices, List<Text> text, int mouseX, int mouseY, float delayTime) {
        // 比较字符串内容而非 Text 对象引用，避免每帧误判为不同文本
        String textStr = text.stream().map(TextUtil::getString).reduce((a, b) -> a + "\n" + b).orElse("");
        if (!textStr.equals(lastTextStr)) {
            resetState(textStr);
            return;
        }
        if (System.currentTimeMillis() > time + (int) (delayTime * 1000)) {  // 开始翻译
            if (state == State.NONE) {
                if (text.stream().filter(t -> TextUtil.isSystemText(t) || TranslateService.notTranslatable(t.getString())).count() == text.size()) {  // 全是系统文本，不用翻译
                    return;
                }
                startTranslation(text);
            }
        }
    }

    private static void resetState(String textStr) {
        time = System.currentTimeMillis();
        lastTextStr = textStr;
        state = State.NONE;
    }

    private static void startTranslation(List<Text> texts) {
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
            translatedOrderedText =  new OrderedText[translatedLines.length];
            // 如果输入行数等于翻译行数，则复制样式，否则不复制
            if (translatedLines.length == texts.size()) {
                for (int i = 0; i < translatedLines.length; i++) {
                    translatedOrderedText[i] = TextUtil.toText(translatedLines[i], texts.get(i)).asOrderedText();
                }
            } else {
                for (int i = 0; i < translatedLines.length; i++) {
                    translatedOrderedText[i] = new LiteralText(translatedLines[i]).asOrderedText();
                }
            }
            state = State.TRANSLATED;
        });
    }

    public static OrderedText[] getTranslatedOrderedText() {
        return translatedOrderedText;
    }
}