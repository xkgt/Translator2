package kgg.translator;

import kgg.translator.command.TranslateCommand;
import kgg.translator.command.TranslateConfigCommand;
import kgg.translator.exception.ErrorCodeException;
import kgg.translator.handler.KeyBindingHandler;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.text.Text;

import java.io.File;

public class TranslatorMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // 创建config/translator/文件夹
        new File("config/translator").mkdirs();

        // 命令
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            TranslateCommand.register(dispatcher);
            TranslateConfigCommand.register(dispatcher);
        });

        // 错误码注入
        ErrorCodeException.setResolver(id -> Text.translatable(id).getString());

        TranslateOptions.init();

        // 保存配置
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            TranslatorConfig.loadAllConfigs();
            TranslateOptions.applyConfig();  // 将core选项同步到SimpleOption
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            TranslatorConfig.saveConfig();
        });
        // 按键注册
        KeyBindingHandler.register();
    }
}