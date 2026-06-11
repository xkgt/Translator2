package kgg.translator.mixin.screen;

import kgg.translator.TranslateService;
import kgg.translator.translator.Source;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.Component;
import net.minecraft.util.CommonColors;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;


@Mixin(BookEditScreen.class)
public abstract class BookEditScreenMixin extends Screen {
    @Shadow private boolean isSigning;
    @Shadow @Final private List<String> pages;
    @Shadow private int currentPage;
    @Shadow @Final private static int TEXT_WIDTH;
    @Unique
    Button translateButton;
    @Unique
    String translateText = null;


    protected BookEditScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("HEAD"))
    public void init(CallbackInfo ci) {
        // 翻译按钮放到done按钮和cancel按钮的中间的下面
        translateButton = addDrawableChild(Button.builder(Component.literal("翻译"), button -> {
            if (!isSigning) {
                CompletableFuture.runAsync(() -> {
                    try {
                        translateText = TranslateService.translate(pages.get(currentPage), Source.BOOK).join();
                    } catch (Exception e) {
                        translateText = e.getMessage();
                    }
                });
            }
        }).dimensions(this.width / 2 + 2 - (98 / 2), 196 + 20 + 4, 98, 20).build());
    }

    @Inject(method = "render", at = @At("RETURN"))
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!isSigning && translateText != null) {
            AtomicInteger y = new AtomicInteger(32);
            textRenderer.getTextHandler().wrapLines(translateText, TEXT_WIDTH, Style.EMPTY, false, (style, start, end) -> {
                Component text = Component.literal(translateText.substring(start, end));
                context.drawText(textRenderer, text, (width + TEXT_WIDTH) / 2 + 20, y.get(), CommonColors.WHITE, false);
                y.addAndGet(textRenderer.fontHeight);
            });
        }
    }

    @Inject(method = "clearDisplayCacheAfterPageChange", at = @At("HEAD"))
    public void changePage(CallbackInfo ci) {
        translateText = null;
    }
}
