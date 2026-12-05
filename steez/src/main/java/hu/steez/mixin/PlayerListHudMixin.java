package hu.steez.mixin;

import hu.steez.module.ModuleManager;
import hu.steez.net.SteezUsers;
import hu.steez.util.R;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A Steez logó a tab-listában a név előtt. */
@Mixin(PlayerListHud.class)
public abstract class PlayerListHudMixin {
    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true, require = 0)
    private void steez$tabLogo(PlayerListEntry entry, CallbackInfoReturnable<Text> cir) {
        if (ModuleManager.tabLogo == null || !ModuleManager.tabLogo.enabled) return;
        Text name = cir.getReturnValue();
        if (name == null) return;
        var me = net.minecraft.client.MinecraftClient.getInstance().player;
        boolean mine = me != null && name.getString().contains(me.getName().getString());
        if (!mine && !SteezUsers.containsSteezName(name.getString())) return;
        cir.setReturnValue(Text.empty().append(R.badgeText()).append(Text.literal(" ")).append(name));
    }
}
