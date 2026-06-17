package kgg.translator.screen;

import kgg.translator.TranslateOptions;
import kgg.translator.TranslatorConfig;
import kgg.translator.event.OptionsScreenAddBodyEvent;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.option.SimpleOptionsScreen;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class OptionsScreen extends SimpleOptionsScreen {
    private static final SimpleOption<?>[] DEFAULT_OPTIONS = createDefaultOptions();

    public OptionsScreen() {
        super(null, MinecraftClient.getInstance().options, Text.translatable("translator.optionscreen.title"), DEFAULT_OPTIONS);
    }

    private static SimpleOption<?>[] createDefaultOptions() {
        ArrayList<SimpleOption<?>> body = new ArrayList<>(List.of(
                TranslateOptions.autoChat, TranslateOptions.chatTip,
                TranslateOptions.autoTooltip, TranslateOptions.autoScoreboard,
                TranslateOptions.autoBossBar, TranslateOptions.autoTitle,
                TranslateOptions.autoSign, TranslateOptions.signCombine,
                TranslateOptions.autoEntityName, TranslateOptions.distance,
                TranslateOptions.autoPlayerName
        ));
        OptionsScreenAddBodyEvent.EVENT.invoker().add(body);
        return body.toArray(new SimpleOption[0]);
    }

    @Override
    public void close() {
        TranslatorConfig.saveConfig();
        super.close();
    }
}
