package kgg.translator.handler;

import kgg.translator.TranslatorConfig;
import kgg.translator.parser.ChatFormatParser;
import kgg.translator.TranslateService;
import kgg.translator.TranslateOptions;
import kgg.translator.translator.Source;
import kgg.translator.util.TextUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class ChatHandler {
    private static final Logger LOGGER = LogManager.getLogger(ChatHandler.class);

    private static final List<MutableText> translatingTexts = new CopyOnWriteArrayList<>();

    private static void refresh() {
        MinecraftClient.getInstance().inGameHud.getChatHud().refresh();
    }

    public static void addAllTip() {
        if (!TranslateOptions.chatTip.getValue()) {  // 添加翻译提示
            return;
        }
        for (ChatHudLine message : MinecraftClient.getInstance().inGameHud.getChatHud().messages) {
            if (message.content() instanceof MutableText text) {
                addTip(text);
            }
        }
        refresh();
    }

    private static void addTip(MutableText text) {
        if (TextUtil.isSystemText(text) || TranslateService.notTranslatable(text.getString())) {
            return;
        }

        if (translatingTexts.contains(text)) {
            text.append(" ").append(TRANSLATING_TIP);
        } else if (getTranslateClickEvent(text) == null) {
            text.append(" ").append(Text.translatable("translator.chat.translate").setStyle(Style.EMPTY
                .withColor(TextColor.fromRgb(65522))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Text.translatable("translator.chat.translate.hover")))
                .withClickEvent(new TranslateClickEvent(text))
                .withInsertion(text.getString())));
        }
    }

    public static void removeTip() {
        for (ChatHudLine message : MinecraftClient.getInstance().inGameHud.getChatHud().messages) {
            if (message.content() instanceof MutableText text) {
                TranslateClickEvent event = getTranslateClickEvent(text);
                if (event != null && !event.translated) {  // 翻译结果不会隐藏
                    text.siblings.removeLast(); // 移除 tip 文本
                    text.siblings.removeLast(); // 移除空格
                }
            }
        }
        refresh();
    }

    public static void handleNewMessage(MutableText text) {
        if (TranslateOptions.autoChat.getValue()) {  // 如果是自动翻译则处理
            translate(text, false);
        } else if (TranslateOptions.chatTip.getValue()) {
            if (MinecraftClient.getInstance().currentScreen instanceof ChatScreen) {
                addTip(text);  // 如果在聊天框内，则添加翻译按钮
            }
        }
    }

    private static final Text TRANSLATING_TIP = Text.translatable("translator.chat.translating")
        .setStyle(Style.EMPTY
            .withColor(TextColor.fromRgb(2259711))
            .withClickEvent(new TranslateClickEvent(null, true)));

    public static void translate(MutableText text, boolean hasTip) {
        if (translatingTexts.contains(text)) {
            return;
        }

        // 提取原文（有tip时排除末尾的提示语，避免[翻译中]被一起送翻）
        String textStr;
        if (hasTip) {
            Text lastSibling = text.siblings.removeLast();
            textStr = TextUtil.getString(text);
            text.siblings.add(lastSibling);
        } else {
            textStr = TextUtil.getString(text);
        }

        if (hasTip) {
            text.siblings.set(text.siblings.size() - 1, TRANSLATING_TIP);
        }

        String toBeTranslated = ChatFormatParser.matchOrDefault(TranslatorConfig.format, textStr);

        LOGGER.debug("Chat translate: format='{}', raw='{}' -> toTranslate='{}'",
                TranslatorConfig.format, textStr, toBeTranslated);
        refresh();
        translatingTexts.add(text);
        TranslateService.translate(toBeTranslated, Source.CHAT).whenComplete((result, throwable) -> {
            Text resultText;
            if (result != null) {
                resultText = createResultText(result, text);
            } else {
                // 提取 cause 的 message，避免显示完整的异常类名
                String errorMsg = throwable.getCause() != null ? throwable.getCause().getMessage() : throwable.getMessage();
                resultText = createErrorText(errorMsg, text, toBeTranslated);
            }
            TranslateClickEvent event = getTranslateClickEvent(text);
            if (event != null) {
                text.siblings.set(text.siblings.size() - 1, resultText);
            } else {
                // 自动翻译时
                text.append(" ").append(resultText);
            }
            translatingTexts.remove(text);
            MinecraftClient.getInstance().execute(ChatHandler::refresh);
        });
    }

    private static final HoverEvent TRANSLATE_HOVER_EVENT = new HoverEvent(HoverEvent.Action.SHOW_TEXT, Text.translatable("translator.chat.retranslate.hover"));

    private static Text createErrorText(String err, MutableText originalText, String original) {
        if (originalText == null) {
            return Text.empty();
        }
        return Text.literal("[" + err + "]").setStyle(Style.EMPTY
            .withColor(TextColor.fromRgb(13378339))
            .withHoverEvent(TRANSLATE_HOVER_EVENT)
            .withClickEvent(new TranslateClickEvent(originalText, true))
            .withInsertion(original));
    }

    private static Text createResultText(String result, MutableText originalText) {
        if (originalText == null) {
            return Text.empty();
        }
        return Text.literal(result).setStyle(Style.EMPTY
            .withColor(TextColor.fromRgb(3145516))
            .withHoverEvent(TRANSLATE_HOVER_EVENT)
            .withClickEvent(new TranslateClickEvent(originalText, true))
            .withInsertion(result));
    }

    /**
     * 获取这个文本的翻译点击事件，可能没有
     */
    @Nullable
    private static TranslateClickEvent getTranslateClickEvent(@Nullable MutableText text) {
        if (text == null || text.siblings.size() < 2) {
            return null;
        }

        Text lastSibling = text.siblings.getLast();
        Style style = lastSibling.getStyle();

        if (style.getClickEvent() instanceof TranslateClickEvent event) {
            return event;
        }

        return null;
    }

    public static class TranslateClickEvent extends ClickEvent {
        public MutableText text;
        public boolean translated;  // 已翻译，再点击不会触发翻译

        public TranslateClickEvent(MutableText text, boolean translated) {
            super(null, "");
            this.text = text;
            this.translated = translated;
        }

        public TranslateClickEvent(MutableText text) {
            this(text, false);
        }
    }
}