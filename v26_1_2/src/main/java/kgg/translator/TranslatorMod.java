package kgg.translator;

import kgg.translator.command.TranslateCommand;
import kgg.translator.command.TranslateConfigCommand;
import kgg.translator.event.TranslatorConfigRegisterEvent;
import kgg.translator.exception.ErrorCodeException;
import kgg.translator.handler.KeyBindingHandler;
import kgg.translator.option.Options;
import kgg.translator.translator.BaiduTranslator;
import kgg.translator.translator.OpenAITranslator;
import kgg.translator.translator.YouDaoTranslator;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.network.chat.Component;

import java.io.File;

public class TranslatorMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // 创建config/translator/文件夹
        new File("config/translator").mkdirs();

        // ---- 翻译器配置UI注入
        registerBuiltinConfigEntries();

        // 命令
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            TranslateCommand.register(dispatcher);
            TranslateConfigCommand.register(dispatcher);
        });

        // 错误码注入
        ErrorCodeException.setResolver(id -> Component.translatable(id).getString());

        Options.init();

        // 保存配置
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            TranslatorConfig.loadAllConfigs();
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            TranslatorConfig.saveConfig();
        });
        // 按键注册
        KeyBindingHandler.register();
    }

    // ==================== 内置翻译器配置UI注册 ====================

    private static void registerBuiltinConfigEntries() {
        TranslatorConfigRegisterEvent.EVENT.register((eb, category, translator) -> {
            if (translator instanceof BaiduTranslator b) {
                category.addEntry(eb.startStrField(Component.literal("AppId"), b.getAppId())
                        .setDefaultValue("").setSaveConsumer(b::setAppId).build());
                category.addEntry(eb.startStrField(Component.literal("AppKey"), b.getAppKey())
                        .setDefaultValue("").setSaveConsumer(b::setAppKey).build());
                category.addEntry(eb.startIntField(Component.literal("QPS"), b.getQPS())
                        .setDefaultValue(1).setMin(1).setMax(50).setSaveConsumer(b::setQPS).build());
            } else if (translator instanceof YouDaoTranslator y) {
                category.addEntry(eb.startStrField(Component.literal("AppKey"), y.getAppId())
                        .setDefaultValue("").setSaveConsumer(y::setAppId).build());
                category.addEntry(eb.startStrField(Component.literal("AppSecret"), y.getAppKey())
                        .setDefaultValue("").setSaveConsumer(y::setAppKey).build());
                category.addEntry(eb.startIntField(Component.literal("QPS"), y.getQPS())
                        .setDefaultValue(1).setMin(1).setMax(50).setSaveConsumer(y::setQPS).build());
            } else if (translator instanceof OpenAITranslator o) {
                category.addEntry(eb.startStrField(Component.literal("Model"), o.getModel())
                        .setDefaultValue("").setSaveConsumer(o::setModel).build());
                category.addEntry(eb.startStrField(Component.literal("URL"), o.getUrl())
                        .setDefaultValue("https://api.openai.com/v1/chat/completions")
                        .setSaveConsumer(o::setUrl).build());
                category.addEntry(eb.startStrField(Component.literal("API Key"), o.getApiKey())
                        .setDefaultValue("").setSaveConsumer(o::setApiKey).build());
            }
        });
    }
}