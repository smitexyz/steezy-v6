package hu.steez.mixin;

import hu.steez.module.ModuleManager;
import hu.steez.util.Skins;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.SkinTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A saját játékos skinjét cseréli a kiválasztott Steez karakterre / egyedi skinre. */
@Mixin(AbstractClientPlayerEntity.class)
public abstract class SkinMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true, require = 0)
    private void steez$skin(CallbackInfoReturnable<SkinTextures> cir) {
        if ((Object) this != MinecraftClient.getInstance().player) return;
        if (ModuleManager.skinChanger == null || !ModuleManager.skinChanger.enabled || !(Skins.active() || hu.steez.util.Capes.style() >= 0)) return;
        cir.setReturnValue(Skins.apply(cir.getReturnValue()));
    }
}
