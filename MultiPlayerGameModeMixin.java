package de.vivi.dropschutz.mixin;

import de.vivi.dropschutz.VivisDropSchutzClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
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
     * Blockiert nur die Drop-TASTE über einem Inventar-Slot (ContainerInput.THROW).
     * Rauswerfen per Maus (Item aufnehmen und außerhalb des Fensters klicken) bleibt erlaubt.
     */
    @Inject(method = "handleContainerInput", at = @At("HEAD"), cancellable = true)
    private void vds$blockDropKey(int containerId, int slotId, int buttonNum, ContainerInput input,
                                  Player player, CallbackInfo ci) {
        AbstractContainerMenu menu = player.containerMenu;
        if (menu == null) return;
        if (input == ContainerInput.THROW && slotId >= 0 && slotId < menu.slots.size()) {
            if (VivisDropSchutzClient.dropBlocked(menu.getSlot(slotId).getItem())) ci.cancel();
        }
    }

    /**
     * Drop-Taste im Spiel (Q / Strg+Q, auch gehalten). Seit 26.3 läuft das über MultiPlayerGameMode.dropItem
     * (früher LocalPlayer.drop). Abbruch am Anfang verhindert auch das Schwingen des Arms.
     */
    @Inject(method = "dropItem", at = @At("HEAD"), cancellable = true)
    private void vds$blockDropKeyInGame(LocalPlayer player, boolean all, CallbackInfo ci) {
        if (VivisDropSchutzClient.dropBlocked(player.getInventory().getSelectedItem())) ci.cancel();
    }

    /**
     * Kreativ-Inventar: Dort laufen Drop-Taste und Maus-Rauswerfen über dasselbe Paket.
     * Blockiert wird nur, solange die Drop-Taste gedrückt ist; Rauswerfen per Maus bleibt erlaubt.
     * require = 0: Weicht der Methodenname in dieser Version ab, startet das Spiel trotzdem.
     */
    @Inject(method = "handleCreativeModeItemDrop", at = @At("HEAD"), cancellable = true, require = 0)
    private void vds$blockCreativeDropKey(ItemStack stack, CallbackInfo ci) {
        if (VivisDropSchutzClient.dropBlocked(stack)
                && VivisDropSchutzClient.physicalDown(Minecraft.getInstance().options.keyDrop)) ci.cancel();
    }
}
