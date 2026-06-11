package kgg.translator.mixin.chat;

import kgg.translator.handler.ChatHandler;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChatComponent.class)
public class ChatComponentMixin {
    @ModifyVariable(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
            at = @At("HEAD"), argsOnly = true)
    public MutableComponent modifyMessage(MutableComponent message) {
        MutableComponent newMessage = MutableComponent.literal("").append(message);
        ChatHandler.handleNewMessage(newMessage);
        return newMessage;
    }
//    @Inject(at = @At("HEAD"), method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V")
//    private void addMessage(Text message, MessageSignatureData signatureData, MessageIndicator indicator, CallbackInfo ci) {
//        ChatHandler.handleNewMessage(message);
//    }
}
