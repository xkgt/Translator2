package kgg.translator.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import kgg.translator.*;
import kgg.translator.modmenu.ModMenuApiImpl;
import kgg.translator.parser.ChatFormatParser;
import kgg.translator.screen.ConfigJsonScreen;
import kgg.translator.translator.Translator;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.text.*;

public class TranslateConfigCommand {
    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        LiteralArgumentBuilder<FabricClientCommandSource> root = ClientCommandManager.literal("transconfig");

        // /trans-config language <from> [<to>]
        root.then(ClientCommandManager.literal("language")
                .executes(TranslateConfigCommand::queryLanguage)
                .then(ClientCommandManager.argument("from", LangArgumentType.lang())
                        .executes(context -> {
                            TranslatorConfig.from = LangArgumentType.getLanguage(context, "from");
                            TranslatorConfig.saveConfig();
                            return queryLanguage(context);
                        })
                        .then(ClientCommandManager.argument("to", LangArgumentType.lang())
                                .executes(context -> {
                                    String from = LangArgumentType.getLanguage(context, "from");
                                    String to = LangArgumentType.getLanguage(context, "to");
                                    TranslatorConfig.from = from;
                                    TranslatorConfig.to = to;
                                    TranslatorConfig.saveConfig();
                                    return queryLanguage(context);
                                }))));

        // /trans-config translator
//        LiteralArgumentBuilder<FabricClientCommandSource> selectNode = ClientCommandManager.literal("translator")
//            .executes(TranslateConfigCommand::queryTranslator);
//        selectNode.then(ClientCommandManager.argument("translator", TranslatorArgumentType.translator())
//            .executes(context -> {
//                Translator translator = TranslatorArgumentType.getTranslator(context, "translator");
//                return selectTranslator(context, translator);
//            }));
//        root.then(selectNode);

        // /trans-config clearcache
        // /trans-config clearcache failed
        root.then(ClientCommandManager.literal("clearcache")
                .executes(context -> {
                    TranslateService.clearCache();
                    context.getSource().sendFeedback(Text.literal("OK"));
                    return 0;
                })
                .then(ClientCommandManager.literal("failed")
                    .executes(context -> {
                        TranslateService.clearFailedCache();
                        context.getSource().sendFeedback(Text.literal("OK"));
                        return 0;
                    })));

        Minecraft client = Minecraft.getInstance();

        // /trans-config config [json]
        root.then(ClientCommandManager.literal("config")
            .executes(context -> {
                client.send(() -> client.setScreen(ModMenuApiImpl.createScreen(null)));
                return 0;})
            .then(ClientCommandManager.literal("json")
                .executes(context -> {
                    client.send(() -> client.setScreen(new ConfigJsonScreen()));
                    return 0;
                })));

        // /trans-config reload
        root.then(ClientCommandManager.literal("reload")
            .executes(context -> {
                TranslatorConfig.loadAllConfigs();
                context.getSource().sendFeedback(Text.literal("OK"));
                return 0;
            }));

        // /trans-config chat-format
        root.then(ClientCommandManager.literal("chat-format")
            .then(ClientCommandManager.argument("format", ChatFormatArgumentType.chatFormat())
                .executes(context -> {
                    TranslatorConfig.format = ChatFormatArgumentType.getChatFormat(context, "format");
                    TranslatorConfig.saveConfig();
                    context.getSource().sendFeedback(Text.literal("OK"));
                    return 0;
                }))
            .executes(context -> {
                context.getSource().sendFeedback(Text.literal("Current format: " + TranslatorConfig.format));
                return 0;
            }));

        dispatcher.register(root);
    }

//    private static int selectTranslator(CommandContext<FabricClientCommandSource> context, Translator translator) {
//        boolean b = TranslatorManager.setTranslator(translator);
//        TranslatorConfig.saveConfig();
//        int a = queryTranslator(context);
//        if (!b) {
//            context.getSource().sendError(Text.translatable("commands.transconfig.querytranslator.unsupported", translator));
//        }
//        return a;
//    }

    private static int queryLanguage(CommandContext<FabricClientCommandSource> context) {
        String from = Text.translatable("language."+TranslatorConfig.from).getString();
        if (from.equals("language."+TranslatorConfig.from)) {
            from = TranslatorConfig.from;
        }
        String to = Text.translatable("language."+TranslatorConfig.to).getString();
        if (to.equals("language."+TranslatorConfig.to)) {
            to = TranslatorConfig.to;
        }

        Text message = Text.translatable("commands.transconfig.querylanguage", from, to);
        context.getSource().sendFeedback(message);
        return 0;
    }

//    private static int queryTranslator(CommandContext<FabricClientCommandSource> context) {
//        Translator translator = TranslatorManager.getCurrent();
//        Text message = Text.translatable("commands.transconfig.querytranslator", translator);
//        context.getSource().sendFeedback(message);
//        if (translator.isConfigured()) {
//            message = Text.translatable("commands.transconfig.querytranslator.configed", translator).withColor(0x00ff00);
//        } else {
//            message = Text.translatable("commands.transconfig.querytranslator.unconfiged", translator).withColor(0xff0000);
//        }
//        context.getSource().sendFeedback(message);
//        return 0;
//    }
}
