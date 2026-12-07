package dev.compat.horsecrowd;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class HorseCrowdMod implements ClientModInitializer {

    public static final Logger LOG = LoggerFactory.getLogger("fbactors-horse-crowd");

    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    @Override
    public void onInitializeClient() {
        KeyMapping open = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.fbactors_horse_crowd.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J,
                "key.categories.fbactors_horse_crowd"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            RoutePicker.tick(mc);
            while (open.consumeClick()) {
                if (mc.screen == null && mc.level != null) {
                    mc.setScreen(new HorseCrowdScreen());
                }
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("horsecrowd").executes(ctx -> {
                    Minecraft mc = Minecraft.getInstance();
                    mc.tell(() -> mc.setScreen(new HorseCrowdScreen()));
                    return Command.SINGLE_SUCCESS;
                })));

        LOG.info("Flashback Actors Horse Crowd loaded. Press J (or run /horsecrowd) in a replay.");
    }

    /** Logs a warning with stack trace only the first time a given key is seen. */
    static void warnOnce(String key, String message, Throwable t) {
        if (WARNED.add(key)) {
            LOG.warn(message, t);
        }
    }
}
