package kgg.translator.event;

import kgg.translator.translator.Translator;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;

/**
 * ModMenu配置界面中每个翻译器注册额外配置项时触发。
 * 第三方翻译器扩展模组通过此事件注入自己的配置UI。
 */
@FunctionalInterface
public interface TranslatorConfigRegisterEvent {
    Event<TranslatorConfigRegisterEvent> EVENT = EventFactory.createArrayBacked(TranslatorConfigRegisterEvent.class,
        (listeners) -> (entryBuilder, category, translator) -> {
            for (TranslatorConfigRegisterEvent listener : listeners) {
                listener.registerConfig(entryBuilder, category, translator);
            }
        });

    /**
     * @param entryBuilder ClothConfig entry构建器
     * @param category     配置分类，可直接addEntry
     * @param translator   当前遍历到的翻译器实例，可用于instanceof判断
     */
    void registerConfig(ConfigEntryBuilder entryBuilder, ConfigCategory category, Translator translator);
}
