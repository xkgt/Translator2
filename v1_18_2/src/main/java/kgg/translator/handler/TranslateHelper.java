package kgg.translator.handler;

import kgg.translator.TranslateService;
import kgg.translator.util.TextUtil;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;

import java.util.function.Consumer;

/**
 * 翻译辅助类，用于 mixin 中同步获取翻译结果。
 * 不阻塞渲染线程：如果缓存命中则直接返回，否则返回原文并异步翻译后回调刷新。
 *
 * <h3>callback 参数说明</h3>
 * <ul>
 *   <li><b>每帧调用的场景</b>（计分板、Boss 血条、标题、实体名）：使用无 callback 版本。
 *       这些调用方每帧都会重新调用，翻译完成后下一帧自然通过返回值获取结果，无需异步通知。</li>
 *   <li><b>有缓存守护的场景</b>（告示牌）：使用带 callback 版本。
 *       调用方通过 callback 接收异步通知来触发重建，避免每帧轮询。</li>
 * </ul>
 *
 * <p><b>禁止</b>在每帧调用的 mixin 中传入非 null callback，否则会在翻译 pending 期间
 * 每帧向 CompletableFuture 注册新的 handler，造成内存堆积。</p>
 */
public class TranslateHelper {

    /**
     * 仅通过返回值获取翻译结果，不注册异步回调。
     * <p>适用于每帧都会重新调用的渲染路径（计分板、Boss 血条、标题、实体名等）。
     * 翻译 pending 期间返回原文，完成后下一帧自动获取翻译结果。</p>
     */
    public static Text translateNoWait(Text text, String source) {
        return translateNoWait(text, null, source);
    }

    /**
     * 同步翻译入口（带异步通知回调）。
     * <p>立即返回 Text；若翻译尚未完成，翻译就绪后通过 callback 通知调用方刷新 UI。</p>
     * <p><b>注意：</b>仅适用于有缓存守护、不会每帧重复调用的场景（如告示牌）。
     * 每帧调用的场景请使用 {@link #translateNoWait(Text, String)}。</p>
     */
    public static Text translateNoWait(Text text, Consumer<Text> callback, String source) {
        String original = TextUtil.getString(text);
        if (TranslateService.notTranslatable(original)) {
            return text;
        }

        // 仅在需要异步通知时才传 callback，避免每帧调用时在 future 上堆积无用 handler
        Consumer<String> onReady = callback != null
                ? translated -> callback.accept(new LiteralText(translated).fillStyle(text.getStyle()))
                : null;

        String result = TranslateService.translateImmediately(original, source, onReady);

        if (result.equals(original)) {
            return text;
        }
        return new LiteralText(result).fillStyle(text.getStyle());
    }
}
