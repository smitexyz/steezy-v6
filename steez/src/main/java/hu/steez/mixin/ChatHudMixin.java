package hu.steez.mixin;

import hu.steez.util.ChatTransform;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Chat-üzenetek átírása: logó a Steez-felhasználók neve mellett, időbélyeg, említés-kiemelés. */
@Mixin(ChatHud.class)
public abstract class ChatHudMixin {
    @ModifyVariable(
            method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V",
            at = @At("HEAD"), argsOnly = true, require = 0)
    private Text steez$chat(Text message) {
        try {
            return ChatTransform.apply(message);
        } catch (Throwable t) {
            return message;
        }
    }
}
