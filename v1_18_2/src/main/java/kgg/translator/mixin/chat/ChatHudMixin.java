package kgg.translator.mixin.chat;

import kgg.translator.handler.ChatHandler;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChatHud.class)
public class ChatHudMixin {
    @Unique
    boolean refresh = false;
    @ModifyVariable(method = "addMessage(Lnet/minecraft/text/Text;IIZ)V",
            at = @At("HEAD"), argsOnly = true)
    public boolean modifyMessage(boolean refresh) {
        this.refresh = refresh;
        return refresh;
    }

    @ModifyVariable(method = "addMessage(Lnet/minecraft/text/Text;IIZ)V",
            at = @At("HEAD"), argsOnly = true)
    public Text modifyMessage(Text message) {
        if  (!refresh) {
            LiteralText newMessage = (LiteralText) new LiteralText("").append(message);
            ChatHandler.handleNewMessage(newMessage);
            return newMessage;
        }
        return message;
    }
}
