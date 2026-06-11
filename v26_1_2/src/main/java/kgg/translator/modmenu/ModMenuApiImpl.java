package kgg.translator.modmenu;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import kgg.translator.TranslateService;
import kgg.translator.TranslatorConfig;
import kgg.translator.TranslatorManager;
import kgg.translator.event.TranslatorConfigRegisterEvent;
import kgg.translator.translator.Translator;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;

public class ModMenuApiImpl implements ModMenuApi {
    private static final Logger LOGGER = LogManager.getLogger(ModMenuApiImpl.class);

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return screen -> createScreen(screen);
    }

    public static Screen createScreen(Screen parent) {
        ConfigBuilder builder = ConfigBuilder.create()
                .setTitle(Component.translatable("translator.modmenu.title"))
                .setParentScreen(parent);
        ConfigEntryBuilder eb = builder.entryBuilder();
        ConfigCategory category = builder.getOrCreateCategory(Component.translatable("translator.modmenu.title"));

        // ---- 翻译语言 ----
        category.addEntry(eb.startStrField(
                        Component.translatable("translator.modmenu.from"), TranslatorConfig.from)
                .setSaveConsumer(s -> TranslatorConfig.from = s)
                .setTooltip(Component.translatable("translator.modmenu.suggestion"))
                .build());
        category.addEntry(eb.startStrField(
                        Component.translatable("translator.modmenu.to"), TranslatorConfig.to)
                .setSaveConsumer(s -> TranslatorConfig.to = s)
                .setTooltip(Component.translatable("translator.modmenu.suggestion"))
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
                Button.builder(
                        Component.literal("添加"),
                        btn -> {
                            if (screen.client != null) {
                                screen.client.setScreen(new AddTranslatorScreen(parent));
                            }
                        }
                ).dimensions(screen.width -50, screen.height - 28, 40, 20).build()));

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
                    Component.literal("──────── " + t.getName() + " ────────")
            ).build());
            // 启用标记
            category.addEntry(eb.startBooleanToggle(Component.literal("启用"), t.isEnabled())
                    .setSaveConsumer(v -> t.setEnabled(v)).build());
            // 删除按钮
            category.addEntry(eb.startBooleanToggle(Component.literal("删除"), false)
                    .setSaveConsumer(v -> {
                        if (v) deleteSet.add(t);
                        else deleteSet.remove(t);
                    })
                    .setTooltip(Component.literal("保存时删除此翻译器"))
                    .build());
            // 通过事件注入类型特定字段（saveConsumer直接修改live实例）
            TranslatorConfigRegisterEvent.EVENT.invoker().registerConfig(eb, category, t);
        }
    }
}