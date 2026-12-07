package de.vivi.dropschutz.mixin;

import de.vivi.dropschutz.ProtectionConfig;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    /** Drop-Taste (Q / Strg+Q, auch gehalten) bei geschütztem Item in der Hand wirkungslos. */
    @Inject(method = "drop(Z)Z", at = @At("HEAD"), cancellable = true)
    private void vds$blockDrop(boolean all, CallbackInfoReturnable<Boolean> cir) {
        LocalPlayer self = (LocalPlayer) (Object) this;
        if (ProtectionConfig.isDropProtected(self.getInventory().getSelectedItem())) {
            cir.setReturnValue(false);
        }
    }
}
