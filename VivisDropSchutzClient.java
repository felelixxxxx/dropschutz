package de.vivi.dropschutz;

import com.mojang.blaze3d.platform.InputConstants;
import de.vivi.dropschutz.gui.ProtectionScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class VivisDropSchutzClient implements ClientModInitializer {
    public static KeyMapping openKey;

    @Override
    public void onInitializeClient() {
        ProtectionConfig.load();

        openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.vivis_dropschutz.open",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("vivis_dropschutz", "main"))));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.consumeClick()) {
                if (client.gui.screen() == null) client.gui.setScreen(new ProtectionScreen());
            }
        });
    }
}
