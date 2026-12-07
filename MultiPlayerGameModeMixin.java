package de.vivi.dropschutz.mixin;

import de.vivi.dropschutz.ProtectionConfig;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
    /**
     * Blockiert nur Drop-Aktionen im Inventar:
     *  - Q über einem Slot (ContainerInput.THROW)
     *  - Klick außerhalb des Fensters mit geschütztem Item am Cursor (Slot -999)
     * Alle anderen Klick-Aktionen laufen unverändert.
     */
    @Inject(method = "handleContainerInput", at = @At("HEAD"), cancellable = true)
    private void vds$blockInventoryDrop(int containerId, int slotId, int buttonNum, ContainerInput input,
                                        Player player, CallbackInfo ci) {
        AbstractContainerMenu menu = player.containerMenu;
        if (menu == null) return;

        if (input == ContainerInput.THROW && slotId >= 0 && slotId < menu.slots.size()) {
            if (ProtectionConfig.isDropProtected(menu.getSlot(slotId).getItem())) ci.cancel();
        } else if (input == ContainerInput.PICKUP && slotId == AbstractContainerMenu.SLOT_CLICKED_OUTSIDE) {
            if (ProtectionConfig.isDropProtected(menu.getCarried())) ci.cancel();
        }
    }

    /**
     * Kreativ-Inventar: Droppen läuft dort nicht über handleContainerInput, sondern über ein eigenes Paket.
     * require = 0: Falls der Methodenname in dieser Version abweicht, startet das Spiel trotzdem.
     */
    @Inject(method = "handleCreativeModeItemDrop", at = @At("HEAD"), cancellable = true, require = 0)
    private void vds$blockCreativeDrop(ItemStack stack, CallbackInfo ci) {
        if (ProtectionConfig.isDropProtected(stack)) ci.cancel();
    }
}
