// TODO(Ravel): Failed to fully resolve file: null cannot be cast to non-null type com.intellij.psi.PsiClass
package kgg.translator.mixin.world;

import kgg.translator.handler.TranslateHelper;
import kgg.translator.option.Options;
import kgg.translator.translator.Source;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Display.TextDisplay.class)
public abstract class TextDisplayEntityMixin extends Display {
    @Shadow @Nullable private Display.TextDisplay.@Nullable TextDisplay clientDisplayCache;
    @Unique
    private boolean translated = false;
    @Unique
    private boolean updated = false;

    public TextDisplayEntityMixin(EntityType<?> entityType, Level world) {
        super(entityType, world);
    }

    @ModifyVariable(method = "cacheDisplay", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    public TextDisplayEntity.LineSplitter getLineSplitter(TextDisplayEntity.LineSplitter splitter) {
        if (translated != Options.autoEntityName.getValue()) {
            translated = Options.autoEntityName.getValue();
            updated = true;
        }

        if (updated) {
            updated = false;
            textLines = null;
        }

        return (text, w) -> {
            if (translated && Options.inRange(getPos())){
                text = TranslateHelper.translateNoWait(text, t -> {
                    updated = true;
                }, Source.ENTITY_NAME);
            }
            return splitter.split(text, w);
        };
    }
}
