package de.vivi.dropschutz;

import com.mojang.blaze3d.platform.InputConstants;
import de.vivi.dropschutz.gui.ProtectionScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.core.registries.BuiltInRegistries;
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

        // Interaktionsschutz: Mit geschütztem Item in der Hand keine Interaktion mit Armor Stands.
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath().equals("armor_stand")
                    && ProtectionConfig.isInteractProtected(player.getItemInHand(hand))) {
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });
    }
}
