package dev.compat.horsecrowd;

import java.lang.reflect.Method;

import net.minecraft.server.MinecraftServer;

/** Reflection access to Flashback's replay server (com.moulberry.flashback). */
final class ReplayApi {

    private ReplayApi() {}

    /** The replay's integrated server, or null when no replay is open. */
    static MinecraftServer server() {
        try {
            Class<?> flashback = Class.forName("com.moulberry.flashback.Flashback", false,
                    ReplayApi.class.getClassLoader());
            Object server = flashback.getMethod("getReplayServer").invoke(null);
            return server instanceof MinecraftServer s ? s : null;
        } catch (Throwable t) {
            return null;
        }
    }

    static int tick(MinecraftServer server) {
        try {
            Method m = server.getClass().getMethod("getReplayTick");
            return (Integer) m.invoke(server);
        } catch (Throwable t) {
            HorseCrowdMod.LOG.warn("Could not read the replay tick; using 0.", t);
            return 0;
        }
    }
}
