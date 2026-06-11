package kgg.translator.modmenu;

import kgg.translator.TranslatorConfig;
import kgg.translator.TranslatorManager;
import kgg.translator.translator.Translator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public class AddTranslatorScreen extends Screen {
    private final Screen parent;

    public AddTranslatorScreen(Screen parent) {
        super(Component.literal("添加翻译器"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        int centerX = this.width / 2;
        int startY = this.height / 2 - 30;

        int i = 0;
        for (String type : TranslatorManager.getRegisteredTypes()) {
            Translator t = TranslatorManager.buildTranslator(type);
            String displayName = t != null ? t.getName() : type;

            this.addDrawableChild(Button.builder(
                    Component.literal(displayName),
                    btn -> onTypeSelected(type)
            ).dimensions(centerX - 100, startY + i * 24, 200, 20).build());
            i++;
        }

        this.addDrawableChild(Button.builder(
                Component.literal("取消"),
                btn -> close()
        ).dimensions(centerX - 100, startY + i * 24 + 8, 200, 20).build());
    }

    private void onTypeSelected(String type) {
        Translator t = TranslatorManager.buildTranslator(type);
        if (t != null) {
            TranslatorManager.addTranslator(t, false);
            TranslatorConfig.saveConfig();
        }
        // 关闭添加页，重新打开 ModMenu 以刷新列表
        if (client != null) {
            client.setScreen(ModMenuApiImpl.createScreen(parent));
        }
    }

    @Override
    public void close() {
        if (client != null) {
            client.setScreen(ModMenuApiImpl.createScreen(parent));
        }
    }
}
