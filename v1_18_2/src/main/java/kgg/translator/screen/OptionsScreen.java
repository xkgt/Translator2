package kgg.translator.screen;

import kgg.translator.TranslatorConfig;
import kgg.translator.event.OptionsScreenAddBodyEvent;
import kgg.translator.TranslateOptions;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.option.SimpleOptionsScreen;
import net.minecraft.client.option.Option;
import net.minecraft.text.TranslatableText;

import java.util.ArrayList;
import java.util.List;

public class OptionsScreen extends SimpleOptionsScreen {
    private static final List<Option> DEFAULT_OPTIONS = createDefaultOptions();

    public OptionsScreen() {
        super(null, MinecraftClient.getInstance().options, new TranslatableText("translator.optionscreen.title"), DEFAULT_OPTIONS.toArray(new Option[0]));
    }

    private static List<Option> createDefaultOptions() {
        ArrayList<Option> body = new ArrayList<>(List.of(
                TranslateOptions.autoChat, TranslateOptions.chatTip,
                TranslateOptions.autoTooltip, TranslateOptions.autoScoreboard,
                TranslateOptions.autoBossBar, TranslateOptions.autoTitle,
                TranslateOptions.autoSign, TranslateOptions.signCombine,
                TranslateOptions.autoEntityName, TranslateOptions.distance,
                TranslateOptions.autoPlayerName
        ));
        OptionsScreenAddBodyEvent.EVENT.invoker().add(body);
        return body;
    }

    @Override
    public void close() {
        TranslatorConfig.saveConfig();
        super.close();
    }
}