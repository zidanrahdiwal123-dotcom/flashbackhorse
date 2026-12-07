package dev.compat.horsecrowd;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Pick the route by clicking the ground in the replay: right-click adds a point (the first one is the
 * start, the direction comes from the following points), left-click finishes and reopens the menu.
 */
final class RoutePicker {

    private static final double REACH = 300.0;

    private static boolean active;
    private static boolean wasUse;
    private static boolean wasAttack;

    private RoutePicker() {}

    static void begin() {
        Minecraft mc = Minecraft.getInstance();
        active = true;
        // start as "pressed" so the click that opened picking is not counted
        wasUse = true;
        wasAttack = true;
        mc.setScreen(null);
    }

    static void tick(Minecraft mc) {
        if (!active) {
            return;
        }
        if (mc.level == null || mc.screen != null) {
            active = false;
            return;
        }
        CrowdSettings s = CrowdSettings.INSTANCE;
        mc.gui.setOverlayMessage(Component.literal(
                "Horse Crowd route: right-click adds a point (" + s.route.size()
                        + "), left-click finishes"), false);

        boolean use = mc.options.keyUse.isDown();
        boolean attack = mc.options.keyAttack.isDown();
        if (use && !wasUse) {
            Vec3 hit = raycast(mc);
            if (hit != null) {
                s.route.add(hit);
            }
        }
        if (attack && !wasAttack) {
            active = false;
            mc.setScreen(new HorseCrowdScreen());
        }
        wasUse = use;
        wasAttack = attack;
    }

    private static Vec3 raycast(Minecraft mc) {
        Entity camera = mc.getCameraEntity();
        if (camera == null) {
            return null;
        }
        HitResult hit = camera.pick(REACH, 1.0F, false);
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : null;
    }
}
