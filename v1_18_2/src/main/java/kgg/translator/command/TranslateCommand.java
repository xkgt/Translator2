package kgg.translator.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import kgg.translator.TranslateService;
import kgg.translator.TranslatorConfig;
import kgg.translator.translator.Source;
import net.fabricmc.fabric.api.client.command.v1.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v1.FabricClientCommandSource;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.*;
import net.minecraft.util.Formatting;

public class TranslateCommand {
    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommandManager.literal("translate")
                .then(ClientCommandManager.argument("text", StringArgumentType.greedyString())
                        .executes(context -> {
                            translate(context, StringArgumentType.getString(context, "text"));
                            return 0;
                        })));
        // 反向翻译
        dispatcher.register(ClientCommandManager.literal("translate-re")
                .then(ClientCommandManager.argument("text", StringArgumentType.greedyString())
                        .executes(context -> {
                            translateReverse(context, StringArgumentType.getString(context, "text"));
                            return 0;
                        })));
    }

    private static void translate(CommandContext<FabricClientCommandSource> context, String text) {
        TranslateService.translate(text, Source.CHAT).thenAccept(result -> {
            Text message = new LiteralText("[结果] " +result).setStyle(Style.EMPTY
                    .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, result))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new LiteralText("点击复制"))));
            MinecraftClient.getInstance().execute(() -> {
                try {
                    context.getSource().sendFeedback(message);
                } catch (Exception ignore) {}
            });
        }).exceptionally(throwable -> {
            String errorMsg = throwable.getCause() != null ? throwable.getCause().getMessage() : throwable.getMessage();
            Text message = new LiteralText("[错误] " + errorMsg).formatted(Formatting.RED);
            MinecraftClient.getInstance().execute(() -> {
                try {
                    context.getSource().sendError(message);
                } catch (Exception ignore) {}
            });
            return null;
        });
//        CompletableFuture.runAsync(() -> {
//            Text message;
//            try {
//                String result = TranslateService.translate(text, Source.CHAT);
//                message = Text.literal("[结果] " +result).setStyle(Style.EMPTY
//                        .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, result))
//                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Text.literal("点击复制"))));
//            } catch (TranslateException e) {
//                message = Text.literal("[错误] " + e.getMessage()).formatted(Formatting.RED);
//            }
//            Text finalMessage = message;
//            MinecraftClient.getInstance().execute(() -> {
//                try {
//                    context.getSource().sendFeedback(finalMessage);
//                } catch (Exception ignore) {}
//            });
//        });
    }

    private static void translateReverse(CommandContext<FabricClientCommandSource> context, String text) {
        String reverseFrom = TranslatorConfig.to;
        String reverseTo = TranslatorConfig.from.equals("auto") ? "en" : TranslatorConfig.from;
        TranslateService.translate(text, reverseFrom, reverseTo, Source.CHAT).thenAccept(result -> {
            Text message = new LiteralText("[结果] " + result).setStyle(Style.EMPTY
                    .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, result))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new LiteralText("点击复制"))));
            MinecraftClient.getInstance().execute(() -> {
                try {
                    context.getSource().sendFeedback(message);
                } catch (Exception ignore) {}
            });
        }).exceptionally(throwable -> {
            String errorMsg = throwable.getCause() != null ? throwable.getCause().getMessage() : throwable.getMessage();
            Text message = new LiteralText("[错误] " + errorMsg).formatted(Formatting.RED);
            MinecraftClient.getInstance().execute(() -> {
                try {
                    context.getSource().sendError(message);
                } catch (Exception ignore) {}
            });
            return null;
        });
    }
}
