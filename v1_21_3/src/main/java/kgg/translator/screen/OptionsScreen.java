package kgg.translator.screen;

import kgg.translator.TranslatorConfig;
import kgg.translator.event.OptionsScreenAddBodyEvent;
import kgg.translator.TranslateOptions;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.option.GameOptionsScreen;
import net.minecraft.text.Text;

public class OptionsScreen extends GameOptionsScreen {
    public OptionsScreen() {
        super(null, MinecraftClient.getInstance().options, Text.translatable("translator.optionscreen.title"));
    }

    @Override
    protected void addOptions() {
        this.body.addAll(
                TranslateOptions.autoChat, TranslateOptions.chatTip,
                TranslateOptions.autoTooltip, TranslateOptions.autoScoreboard,
                TranslateOptions.autoBossBar, TranslateOptions.autoTitle,
                TranslateOptions.autoSign, TranslateOptions.signCombine,
                TranslateOptions.autoEntityName, TranslateOptions.distance,
                TranslateOptions.autoPlayerName
        );
        OptionsScreenAddBodyEvent.EVENT.invoker().add(this.body);
    }

    @Override
    public void close() {
        TranslatorConfig.saveConfig();
        super.close();
    }
}