package de.vivi.dropschutz;

import com.mojang.blaze3d.platform.InputConstants;
import de.vivi.dropschutz.gui.ProtectionScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public class VivisDropSchutzClient implements ClientModInitializer {
    public static KeyMapping openKey;
    public static KeyMapping overrideKey;

    @Override
    public void onInitializeClient() {
        ProtectionConfig.load();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("vivis_dropschutz", "main"));

        openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.vivis_dropschutz.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, category));

        // Gedrückt halten: Drop-Schutz ist währenddessen aufgehoben (frei belegbar in den Steuerungs-Einstellungen).
        overrideKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.vivis_dropschutz.override", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.consumeClick()) {
                if (client.gui.screen() == null) client.gui.setScreen(new ProtectionScreen());
            }
        });
    }

    /** Tatsächlicher Tastenzustand - funktioniert auch bei geöffnetem Inventar. */
    public static boolean physicalDown(KeyMapping km) {
        try {
            InputConstants.Key key = InputConstants.getKey(km.saveString());
            if (key.getType() == InputConstants.Type.KEYSYM) {
                return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key.getValue());
            }
        } catch (Exception ignored) {
        }
        return km.isDown();
    }

    public static boolean overrideHeld() {
        return overrideKey != null && physicalDown(overrideKey);
    }

    /** True, wenn das Droppen dieses Items gerade blockiert werden soll. */
    public static boolean dropBlocked(ItemStack stack) {
        return ProtectionConfig.isDropProtected(stack) && !overrideHeld();
    }
}
