package kgg.translator.mixin.world;

import com.llamalad7.mixinextras.sugar.Local;
import kgg.translator.handler.TranslateHelper;
import kgg.translator.TranslateOptions;
import kgg.translator.translator.Source;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin<S extends EntityRenderState> {
    /**
     * 修改传入的text值
     */
    @ModifyVariable(method = "renderLabelIfPresent", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private Text getText(Text text, @Local(argsOnly = true) S state) {
        if (!TranslateOptions.autoEntityName.getValue()) return text;
        if (!TranslateOptions.inRange(new Vec3d(state.x, state.y, state.z))) return text;

        if (state instanceof PlayerEntityRenderState) {
            if (TranslateOptions.autoPlayerName.getValue()) {
                return TranslateHelper.translateNoWait(text, Source.PLAYER_NAME);
            } else {
                return text;
            }
        }
        return TranslateHelper.translateNoWait(text, Source.ENTITY_NAME);
    }
}
