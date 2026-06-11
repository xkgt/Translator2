package kgg.translator.handler;

import kgg.translator.TranslatorConfig;
import kgg.translator.TranslatorManager;
import kgg.translator.parser.ChatFormatParser;
import kgg.translator.TranslateService;
import kgg.translator.option.Options;
import kgg.translator.translator.Source;
import kgg.translator.util.MinecraftStringUtil;
import kgg.translator.util.TextUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class ChatHandler {
    private static final Logger LOGGER = LogManager.getLogger(ChatHandler.class);

    private static final List<MutableComponent> translatingTexts = new CopyOnWriteArrayList<>();

    private static void refresh() {
        Minecraft.getInstance().inGameHud.getChatHud().refresh();
    }

    public static void addAllTip() {
        if (!Options.chatTip.getValue()) {  // 添加翻译提示
            return;
        }
        for (GuiMessage message : Minecraft.getInstance().inGameHud.getChatHud().messages) {
//            MutableText text = initText(message.content());
//            if (text != null) {
            if (message.content() instanceof MutableComponent text) {
                addTip(text);
            }
//            }
        }
        refresh();
    }

    private static void addTip(MutableComponent text) {
        if (TextUtil.isSystemText(text) || TranslateService.notTranslatable(text.getString())) {
            return;
        }

        if (translatingTexts.contains(text)) {
            text.append(" ").append(TRANSLATING_TIP);
        } else if (getTranslateClickEvent(text) == null) {
            text.append(" ").append(MutableComponent.literal("[翻译]").setStyle(Style.EMPTY
                .withColor(TextColor.fromRgb(65522))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, MutableComponent.literal("点击翻译")))
                .withClickEvent(new TranslateClickEvent(text))
                .withInsertion(text.getString())));
        }
    }

    public static void removeTip() {
        for (GuiMessage message : Minecraft.getInstance().inGameHud.getChatHud().messages) {
            if (message.content() instanceof MutableComponent text) {
                TranslateClickEvent event = getTranslateClickEvent(text);
                if (event != null && !event.translated) {  // 翻译结果不会隐藏
                    text.siblings.removeLast(); // 移除 tip 文本
                    text.siblings.removeLast(); // 移除空格
                }
            }
        }
        refresh();
    }

    public static void handleNewMessage(MutableComponent text) {
        if (Options.autoChat.getValue()) {  // 如果是自动翻译则处理
            translate(text, false);
        } else if (Options.chatTip.getValue()) {
            if (Minecraft.getInstance().currentScreen instanceof ChatScreen) {
                addTip(text);  // 如果在聊天框内，则添加翻译按钮
            }
        }
    }

    private static final MutableComponent TRANSLATING_TIP = MutableComponent.literal("[翻译中]")
        .setStyle(Style.EMPTY
            .withColor(TextColor.fromRgb(2259711))
            .withClickEvent(new TranslateClickEvent(null, true)));

    public static void translate(MutableComponent text, boolean hasTip) {
        if (translatingTexts.contains(text)) {
            return;
        }

        if (hasTip) {
            text.siblings.set(text.siblings.size() - 1, TRANSLATING_TIP);
        }

        String textStr = TextUtil.getString(text);
        String toBeTranslated = ChatFormatParser.matchOrDefault(TranslatorConfig.format, textStr);

        translatingTexts.add(text);
        TranslateService.translate(toBeTranslated, Source.CHAT).whenComplete((result, throwable) -> {
            MutableComponent resultText;
            if (result != null) {
                resultText = createResultText(result, text);
            } else {
                resultText = createErrorText(throwable.getMessage(), text, toBeTranslated);
            }
            TranslateClickEvent event = getTranslateClickEvent(text);
            if (event != null) {
                text.siblings.set(text.siblings.size() - 1, resultText);
            } else {
                // 自动翻译时
                text.append(" ").append(resultText);
            }
            Minecraft.getInstance().execute(ChatHandler::refresh);
        });
//        CompletableFuture.supplyAsync(() -> {
//            try {
//                String result = TranslateService.cachedTranslate(t, Source.CHAT);
//                return createResultText(result, text);
//            } catch (Exception e) {
//                return createErrorText(e.getMessage(), text, toBeTranslated);
//            }
//        }).thenAccept(result -> {
//            translatingTexts.remove(text);
//            TranslateClickEvent event = getTranslateClickEvent(text);
//            if (event != null) {
//                text.siblings.set(text.siblings.size() - 1, result);
//            } else {
//                text.append(" ").append(result);
//            }
//            MinecraftClient.getInstance().execute(ChatHandler::refresh);
//        });
    }

//    public static void translateWithTip(MutableText text) {
//        if (text == null || translatingTexts.contains(text)) {
//            return;
//        }
//        text.siblings.removeLast();
//        translateWithoutTip(text);  // 获得没有提示按钮时的文本
//        text.siblings.add(TRANSLATING_TIP);
//        refresh();
//    }

    private static final HoverEvent TRANSLATE_HOVER_EVENT = new HoverEvent(HoverEvent.Action.SHOW_TEXT, MutableComponent.literal("点击重新翻译"));

    private static MutableComponent createErrorText(String err, MutableComponent originalText, String original) {
        if (originalText == null) {
            return MutableComponent.empty();
        }
        return MutableComponent.literal("[" + err + "]").setStyle(Style.EMPTY
            .withColor(TextColor.fromRgb(13378339))
            .withHoverEvent(TRANSLATE_HOVER_EVENT)
            .withClickEvent(new TranslateClickEvent(originalText, true))
            .withInsertion(original));
    }

    private static MutableComponent createResultText(String result, MutableComponent originalText) {
        if (originalText == null) {
            return MutableComponent.empty();
        }
        return MutableComponent.literal(result).setStyle(Style.EMPTY
            .withColor(TextColor.fromRgb(3145516))
            .withHoverEvent(TRANSLATE_HOVER_EVENT)
            .withClickEvent(new TranslateClickEvent(originalText, true))
            .withInsertion(result));
    }

    /**
     * 将文本转成可修改的文本，如果返回空，无法添加翻译
     */
//    private static void initText(MutableText text) {
//        if (!(mutableText.siblings instanceof ArrayList<Text>)) {
//            mutableText.siblings = new ArrayList<>(mutableText.siblings);
//        }
//
//        return mutableText;
//    }

    /**
     * 获取这个文本的翻译点击事件，可能没有
     */
    @Nullable
    private static TranslateClickEvent getTranslateClickEvent(@Nullable MutableComponent text) {
        if (text == null || text.siblings.size() < 2) {
            return null;
        }

        MutableComponent lastSibling = text.siblings.getLast();
        Style style = lastSibling.getStyle();

        if (style.getClickEvent() instanceof TranslateClickEvent event) {
            return event;
        }

        return null;
    }

    public static class TranslateClickEvent extends ClickEvent {
        public MutableComponent text;
        public boolean translated;  // 已翻译，再点击不会触发翻译

        public TranslateClickEvent(MutableComponent text, boolean translated) {
            super(null, "");
            this.text = text;
            this.translated = translated;
        }

        public TranslateClickEvent(MutableComponent text) {
            this(text, false);
        }
    }
}