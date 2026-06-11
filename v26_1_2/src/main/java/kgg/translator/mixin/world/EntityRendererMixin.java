package kgg.translator.mixin.world;

import com.llamalad7.mixinextras.sugar.Local;
import kgg.translator.handler.TranslateHelper;
import kgg.translator.option.Options;
import kgg.translator.translator.Source;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin<S extends EntityRenderState> {
    /**
     * 修改传入的text值
     */
    @ModifyVariable(method = "renderNameTag", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private Component getText(Component text, @Local(argsOnly = true) S state) {
        if (!Options.autoEntityName.getValue()) return text;
        if (!Options.inRange(new Vec3d(state.x, state.y, state.z))) return text;

        if (state instanceof PlayerRenderState) {
            if (Options.autoPlayerName.getValue()) {
                return TranslateHelper.translateNoWait(text, Source.PLAYER_NAME);
            } else {
                return text;
            }
        }
        return TranslateHelper.translateNoWait(text, Source.ENTITY_NAME);
    }
}
