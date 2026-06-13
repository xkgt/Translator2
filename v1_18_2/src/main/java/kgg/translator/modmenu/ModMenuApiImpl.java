package kgg.translator.modmenu;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import kgg.translator.TranslateService;
import kgg.translator.TranslatorConfig;
import kgg.translator.TranslatorManager;
import kgg.translator.event.TranslatorConfigRegisterEvent;
import kgg.translator.translator.BaiduTranslator;
import kgg.translator.translator.OpenAITranslator;
import kgg.translator.translator.Translator;
import kgg.translator.translator.YouDaoTranslator;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;

public class ModMenuApiImpl implements ModMenuApi {
    private static final Logger LOGGER = LogManager.getLogger(ModMenuApiImpl.class);

    static {
        registerBuiltinConfigEntries();
    }

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return screen -> createScreen(screen);
    }

    public static Screen createScreen(Screen parent) {
        ConfigBuilder builder = ConfigBuilder.create()
                .setTitle(new TranslatableText("translator.modmenu.title"))
                .setParentScreen(parent);
        ConfigEntryBuilder eb = builder.entryBuilder();
        ConfigCategory category = builder.getOrCreateCategory(new TranslatableText("translator.modmenu.title"));

        // ---- 翻译语言 ----
        category.addEntry(eb.startStrField(
                        new TranslatableText("translator.modmenu.from"), TranslatorConfig.from)
                .setSaveConsumer(s -> TranslatorConfig.from = s)
                .setTooltip(new TranslatableText("translator.modmenu.suggestion"))
                .build());
        category.addEntry(eb.startStrField(
                        new TranslatableText("translator.modmenu.to"), TranslatorConfig.to)
                .setSaveConsumer(s -> TranslatorConfig.to = s)
                .setTooltip(new TranslatableText("translator.modmenu.suggestion"))
                .build());

        // ---- 翻译器列表 + 删除标记 ----
        Set<Translator> deleteSet = new HashSet<>();
        buildTranslatorSections(eb, category, deleteSet);

        builder.setSavingRunnable(() -> {
            // 先处理删除（saveConsumer已在删除toggle时标记）
            if (!deleteSet.isEmpty()) {
                List<Translator> remaining = TranslatorManager.getTranslators().stream()
                        .filter(t -> !deleteSet.contains(t))
                        .toList();
                TranslatorManager.reinitialize(remaining);
                LOGGER.info("Removed {} translator(s)", deleteSet.size());
            }
            LOGGER.info("ModMenu saving: {} translator(s)", TranslatorManager.getTranslators().size());
            for (Translator t : TranslatorManager.getTranslators()) {
                LOGGER.info("  - {} (type={}, configured={})", t.getName(), t.getType(), t.isConfigured());
            }
            TranslatorConfig.saveConfig();
            TranslateService.reinitializePool();
        });

        // 底部添加按钮
        builder.setAfterInitConsumer(screen -> screen.addDrawableChild(
                new ButtonWidget(
                        screen.width - 50, screen.height - 28, 40, 20,
                        new LiteralText("添加"),
                        btn -> {
                            if (screen.client != null) {
                                screen.client.setScreen(new AddTranslatorScreen(parent));
                            }
                        }
                )));

        return builder.build();
    }

    // ==================== 翻译器扁平列表构建 ====================

    private static void buildTranslatorSections(
            ConfigEntryBuilder eb, ConfigCategory category, Set<Translator> deleteSet) {
        List<Translator> current = TranslatorManager.getTranslators();
        LOGGER.info("ModMenu: {} translator(s) loaded", current.size());
        for (Translator t : current) {
            // 分隔标题
            category.addEntry(eb.startTextDescription(
                    new LiteralText("──────── " + t.getName() + " ────────")
            ).build());
            // 启用标记
            category.addEntry(eb.startBooleanToggle(new LiteralText("启用"), t.isEnabled())
                    .setSaveConsumer(v -> t.setEnabled(v)).build());
            // 删除按钮
            category.addEntry(eb.startBooleanToggle(new LiteralText("删除"), false)
                    .setSaveConsumer(v -> {
                        if (v) deleteSet.add(t);
                        else deleteSet.remove(t);
                    })
                    .setTooltip(new LiteralText("保存时删除此翻译器"))
                    .build());
            // 通过事件注入类型特定字段（saveConsumer直接修改live实例）
            TranslatorConfigRegisterEvent.EVENT.invoker().registerConfig(eb, category, t);
        }
    }

    // ==================== 内置翻译器配置UI注册 ====================

    private static void registerBuiltinConfigEntries() {
        TranslatorConfigRegisterEvent.EVENT.register((eb, category, translator) -> {
            if (translator instanceof BaiduTranslator b) {
                category.addEntry(eb.startStrField(new LiteralText("AppId"), b.getAppId())
                        .setDefaultValue("").setSaveConsumer(b::setAppId).build());
                category.addEntry(eb.startStrField(new LiteralText("AppKey"), b.getAppKey())
                        .setDefaultValue("").setSaveConsumer(b::setAppKey).build());
                category.addEntry(eb.startIntField(new LiteralText("QPS"), b.getQPS())
                        .setDefaultValue(1).setMin(1).setMax(50).setSaveConsumer(b::setQPS).build());
            } else if (translator instanceof YouDaoTranslator y) {
                category.addEntry(eb.startStrField(new LiteralText("AppKey"), y.getAppId())
                        .setDefaultValue("").setSaveConsumer(y::setAppId).build());
                category.addEntry(eb.startStrField(new LiteralText("AppSecret"), y.getAppKey())
                        .setDefaultValue("").setSaveConsumer(y::setAppKey).build());
                category.addEntry(eb.startIntField(new LiteralText("QPS"), y.getQPS())
                        .setDefaultValue(1).setMin(1).setMax(50).setSaveConsumer(y::setQPS).build());
            } else if (translator instanceof OpenAITranslator o) {
                category.addEntry(eb.startStrField(new LiteralText("Model"), o.getModel())
                        .setDefaultValue("").setSaveConsumer(o::setModel).build());
                category.addEntry(eb.startStrField(new LiteralText("URL"), o.getUrl())
                        .setDefaultValue("https://api.openai.com/v1/chat/completions")
                        .setSaveConsumer(o::setUrl).build());
                category.addEntry(eb.startStrField(new LiteralText("API Key"), o.getApiKey())
                        .setDefaultValue("").setSaveConsumer(o::setApiKey).build());
                category.addEntry(eb.startIntField(new LiteralText("QPS"), o.getQPS())
                        .setDefaultValue(4).setMin(1).setMax(50).setSaveConsumer(o::setQPS).build());
                category.addEntry(eb.startBooleanToggle(new LiteralText("启用思考"), o.isEnableThinking())
                        .setDefaultValue(false).setSaveConsumer(o::setEnableThinking).build());
            }
        });
    }
}