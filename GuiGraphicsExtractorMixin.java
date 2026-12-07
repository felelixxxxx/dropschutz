package de.vivi.dropschutz.mixin;

import de.vivi.dropschutz.LockRenderer;
import de.vivi.dropschutz.ProtectionConfig;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorMixin {
    /** Wird für Hotbar, Inventar, Truhen und andere Container verwendet. */
    @Inject(method = "itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @At("TAIL"))
    private void vds$drawLock(Font font, ItemStack stack, int x, int y, String countOverride, CallbackInfo ci) {
        if (stack.isEmpty()) return;
        boolean drop = ProtectionConfig.isDropProtected(stack);
        boolean interact = ProtectionConfig.isInteractProtected(stack);
        if (drop || interact) LockRenderer.draw((GuiGraphicsExtractor) (Object) this, x, y, drop, interact);
    }
}
