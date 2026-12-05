package hu.steez.mixin;

import hu.steez.module.ModuleManager;
import hu.steez.net.SteezUsers;
import hu.steez.util.R;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A Steez logó a játékos neve (nametag) mellett. */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true, require = 0)
    private void steez$logo(CallbackInfoReturnable<Text> cir) {
        Entity self = (Entity) (Object) this;
        if (!(self instanceof PlayerEntity)) return;
        if (ModuleManager.nametagLogo == null || !ModuleManager.nametagLogo.enabled) return;
        if (!SteezUsers.isSteezName(self.getName().getString())) return;
        cir.setReturnValue(Text.empty().append(R.badgeText()).append(Text.literal(" ")).append(cir.getReturnValue()));
    }
}
