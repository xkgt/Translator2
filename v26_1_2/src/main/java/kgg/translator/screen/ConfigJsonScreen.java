package kgg.translator.screen;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import kgg.translator.TranslatorConfig;
import kgg.translator.modmenu.ModMenuApiImpl;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

public class ConfigJsonScreen extends Screen {
    private final EditBox configFieldWidget;
    private boolean needLoad = false;

    public ConfigJsonScreen() {
        super(Component.translatable("translator.configscreen.title"));
        configFieldWidget = new TextFieldWidget(Minecraft.getInstance().textRenderer, 200, 20, Component.translatable("translator.configscreen.edit"));
        configFieldWidget.setMaxLength(99999);
        load();
        configFieldWidget.setEditable(true);
    }

    private void load() {
        String txt = TranslatorConfig.readResourceFile("config.json");
        configFieldWidget.setText(txt);
    }

    @Override
    protected void init() {
        if (needLoad) {
            load();
            needLoad = false;
        }
        configFieldWidget.setPosition(this.width / 2 - 100, this.height / 4 + 30);
        addDrawableChild(configFieldWidget);
        addDrawableChild(Button.builder(Component.translatable("translator.configscreen.save"), e -> save()).dimensions(this.width / 2 - 100, this.height / 4 + 96, 200, 20).build());
        Button btn = addDrawableChild(Button.builder(Component.translatable("translator.configscreen.modmenu"), e -> {
            needLoad = true;
            client.setScreen(ModMenuApiImpl.createScreen(this));
        })
            .dimensions(this.width / 2 - 100, this.height / 4 + 118, 200, 20).build());
        btn.active = FabricLoader.getInstance().isModLoaded("cloth-config");
    }

    private void save() {
        String str = configFieldWidget.getText();
        LocalPlayer player = client.player;
        try {
            JsonObject object = JsonParser.parseString(str).getAsJsonObject();
            TranslatorConfig.loadConfig(str);
            if (player != null) {
                player.sendMessage(Component.literal("OK"), false);
            }
        } catch (JsonSyntaxException e) {
            if (player != null) {
                player.sendMessage(Component.literal("Invalid json"), false);
            }
        }
    }

    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 15, 16777215);
    }
}
