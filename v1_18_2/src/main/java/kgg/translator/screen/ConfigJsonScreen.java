package kgg.translator.screen;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import kgg.translator.TranslatorConfig;
import kgg.translator.modmenu.ModMenuApiImpl;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
import net.minecraft.text.TranslatableText;

public class ConfigJsonScreen extends Screen {
    private final TextFieldWidget configFieldWidget;
    private boolean needLoad = false;

    public ConfigJsonScreen() {
        super(new TranslatableText("translator.configscreen.title"));
        configFieldWidget = new TextFieldWidget(MinecraftClient.getInstance().textRenderer, this.width / 2 + 100, 0, 200, 20, new TranslatableText("translator.configscreen.edit"));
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
        addDrawableChild(configFieldWidget);
        addDrawableChild(new ButtonWidget(this.width / 2 - 100, this.height / 4 + 96, 200, 20, new TranslatableText("translator.configscreen.save"), e -> save()));
        ButtonWidget btn = addDrawableChild(new ButtonWidget(this.width / 2 - 100, this.height / 4 + 118, 200, 20, new TranslatableText("translator.configscreen.modmenu"), e -> {
            needLoad = true;
            client.setScreen(ModMenuApiImpl.createScreen(this));
        }));
        btn.active = FabricLoader.getInstance().isModLoaded("cloth-config");
    }

    private void save() {
        String str = configFieldWidget.getText();
        ClientPlayerEntity player = client.player;
        try {
            JsonObject object = JsonParser.parseString(str).getAsJsonObject();
            TranslatorConfig.loadConfig(str);
            if (player != null) {
                player.sendMessage(new LiteralText("OK"), false);
            }
        } catch (JsonSyntaxException e) {
            if (player != null) {
                player.sendMessage(new LiteralText("Invalid json"), false);
            }
        }
    }

    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        super.render(matrices, mouseX, mouseY, delta);
        drawCenteredTextWithShadow(matrices, this.textRenderer, this.title.asOrderedText(), this.width / 2, 15, 16777215);
    }
}
