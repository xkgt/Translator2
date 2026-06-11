package kgg.translator.handler;

import kgg.translator.TranslateService;
import kgg.translator.util.TextUtil;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/**
 * 翻译辅助类，用于 mixin 中同步获取翻译结果。
 * 不阻塞渲染线程：如果缓存命中则直接返回，否则返回原文并异步翻译后回调刷新。
 */
public class TranslateHelper {

    /**
     * 同步翻译入口（无回调）。
     * 立即返回：缓存命中→翻译结果，否则→原文（异步翻译中）。
     */
    public static Component translateNoWait(Component text, String source) {
        return translateNoWait(text, null, source);
    }

    /**
     * 同步翻译入口（带回调）。
     * 立即返回 Text，翻译完成后通过 callback 通知调用方刷新。
     */
    public static Component translateNoWait(Component text, Consumer<Component> callback, String source) {
        String original = TextUtil.getString(text);
        if (TranslateService.notTranslatable(original)) {
            return text;
        }

        String result = TranslateService.translateImmediately(original, source, translated -> {
            if (callback != null) {
                callback.accept(Component.literal(translated).fillStyle(text.getStyle()));
            }
        });

        if (result.equals(original)) {
            return text;
        }
        return Component.literal(result).fillStyle(text.getStyle());
    }
}
