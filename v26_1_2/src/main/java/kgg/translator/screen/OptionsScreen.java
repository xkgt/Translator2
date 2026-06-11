package kgg.translator.screen;

import kgg.translator.TranslatorConfig;
import kgg.translator.event.OptionsScreenAddBodyEvent;
import kgg.translator.option.Options;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;

public class OptionsScreen extends OptionsSubScreen {
    public OptionsScreen() {
        super(null, Minecraft.getInstance().options, Component.translatable("translator.optionscreen.title"));
    }

    @Override
    protected void addOptions() {
        this.body.addAll(
                Options.autoChat, Options.chatTip,
                Options.autoTooltip, Options.autoScoreboard,
                Options.autoBossBar, Options.autoTitle,
                Options.autoSign, Options.signCombine,
                Options.autoEntityName, Options.distance,
                Options.autoPlayerName
        );
        OptionsScreenAddBodyEvent.EVENT.invoker().add(this.body);
    }

    @Override
    public void close() {
        TranslatorConfig.saveConfig();
        super.close();
    }
}