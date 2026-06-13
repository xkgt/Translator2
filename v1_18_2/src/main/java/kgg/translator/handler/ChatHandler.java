package kgg.translator.handler;

import kgg.translator.CoreOptions;
import kgg.translator.TranslatorConfig;
import kgg.translator.parser.ChatFormatParser;
import kgg.translator.TranslateService;
import kgg.translator.translator.Source;
import kgg.translator.util.TextUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.text.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class ChatHandler {
    private static final Logger LOGGER = LogManager.getLogger(ChatHandler.class);

    private static final List<BaseText> translatingTexts = new CopyOnWriteArrayList<>();

    private static void refresh() {
        MinecraftClient.getInstance().inGameHud.getChatHud().reset();
    }

    public static void addAllTip() {
        if (!CoreOptions.INSTANCE.chatTip) {  // 添加翻译提示
            return;
        }
        for (ChatHudLine message : MinecraftClient.getInstance().inGameHud.getChatHud().messages) {
            if (message.getText() instanceof BaseText text) {
                addTip(text);
            }
//            }
        }
        refresh();
    }

    private static void addTip(BaseText text) {
        if (TextUtil.isSystemText(text) || TranslateService.notTranslatable(text.getString())) {
            return;
        }

        if (translatingTexts.contains(text)) {
            text.append(" ").append(TRANSLATING_TIP);
        } else if (getTranslateClickEvent(text) == null) {
            text.append(" ").append(new TranslatableText("translator.chat.translate").setStyle(Style.EMPTY
                .withColor(TextColor.fromRgb(65522))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new TranslatableText("translator.chat.translate.hover")))
                .withClickEvent(new TranslateClickEvent(text))
                .withInsertion(text.getString())));
        }
    }

    public static void removeTip() {
        for (ChatHudLine message : MinecraftClient.getInstance().inGameHud.getChatHud().messages) {
            if (message.getText() instanceof BaseText text) {
                TranslateClickEvent event = getTranslateClickEvent(text);
                if (event != null && !event.translated) {  // 翻译结果不会隐藏
                    text.getSiblings().remove(text.getSiblings().size() - 1); // 移除 tip 文本
                    text.getSiblings().remove(text.getSiblings().size() - 1); // 移除空格
                }
            }
        }
        refresh();
    }

    public static void handleNewMessage(BaseText text) {
        if (CoreOptions.INSTANCE.autoChat) {  // 如果是自动翻译则处理
            translate(text, false);
        } else if (CoreOptions.INSTANCE.chatTip) {
            if (MinecraftClient.getInstance().currentScreen instanceof ChatScreen) {
                addTip(text);  // 如果在聊天框内，则添加翻译按钮
            }
        }
    }

    private static final Text TRANSLATING_TIP = new TranslatableText("translator.chat.translating")
        .setStyle(Style.EMPTY
            .withColor(TextColor.fromRgb(2259711))
            .withClickEvent(new TranslateClickEvent(null, true)));

    public static void translate(BaseText text, boolean hasTip) {
        if (translatingTexts.contains(text)) {
            return;
        }

        // 提取原文（有tip时排除末尾的提示语，避免[翻译中]被一起送翻）
        String textStr;
        if (hasTip) {
            Text lastSibling = text.getSiblings().remove(text.getSiblings().size() - 1);
            textStr = TextUtil.getString(text);
            text.getSiblings().add(lastSibling);
        } else {
            textStr = TextUtil.getString(text);
        }

        if (hasTip) {
            text.getSiblings().set(text.getSiblings().size() - 1, TRANSLATING_TIP);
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
                text.getSiblings().set(text.getSiblings().size() - 1, resultText);
            } else {
                // 自动翻译时
                text.append(" ").append(resultText);
            }
            MinecraftClient.getInstance().execute(ChatHandler::refresh);
        });
    }

    private static final HoverEvent TRANSLATE_HOVER_EVENT = new HoverEvent(HoverEvent.Action.SHOW_TEXT, new TranslatableText("translator.chat.retranslate.hover"));

    private static Text createErrorText(String err, BaseText originalText, String original) {
        if (originalText == null) {
            return new LiteralText("");
        }
        return new LiteralText("[" + err + "]").setStyle(Style.EMPTY
            .withColor(TextColor.fromRgb(13378339))
            .withHoverEvent(TRANSLATE_HOVER_EVENT)
            .withClickEvent(new TranslateClickEvent(originalText, true))
            .withInsertion(original));
    }

    private static Text createResultText(String result, BaseText originalText) {
        if (originalText == null) {
            return new LiteralText("");
        }
        return new LiteralText(result).setStyle(Style.EMPTY
            .withColor(TextColor.fromRgb(3145516))
            .withHoverEvent(TRANSLATE_HOVER_EVENT)
            .withClickEvent(new TranslateClickEvent(originalText, true))
            .withInsertion(result));
    }

    /**
     * 获取这个文本的翻译点击事件，可能没有
     */
    @Nullable
    private static TranslateClickEvent getTranslateClickEvent(@Nullable BaseText text) {
        if (text == null || text.getSiblings().size() < 2) {
            return null;
        }

        Text lastSibling = text.getSiblings().get(text.getSiblings().size() - 1);
        Style style = lastSibling.getStyle();

        if (style.getClickEvent() instanceof TranslateClickEvent event) {
            return event;
        }

        return null;
    }

    public static class TranslateClickEvent extends ClickEvent {
        public BaseText text;
        public boolean translated;  // 已翻译，再点击不会触发翻译

        public TranslateClickEvent(BaseText text, boolean translated) {
            super(null, "");
            this.text = text;
            this.translated = translated;
        }

        public TranslateClickEvent(BaseText text) {
            this(text, false);
        }
    }
}