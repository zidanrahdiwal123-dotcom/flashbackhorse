package dev.compat.horsecrowd;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Reflection bridge to Flashback Actors (pdx.dev.fbactors). Resolved lazily, so no Actors jar is needed to build. */
final class ActorsApi {

    private static final String B = "pdx.dev.fbactors.";

    private static boolean tried;
    private static boolean ok;
    static String error = "";

    private static Constructor<?> takeCtor;
    private static Constructor<?> frameCtor;
    private static Constructor<?> vehicleCtor;
    private static Constructor<?> equipCtor;
    private static Method rideMount;
    private static Method packFlags;
    private static Method managerAdd;
    private static Method save;
    private static Method applyFile;
    private static Method scanPools;
    private static Method poolName;
    private static Method poolSkins;
    private static Field fActors;
    private static Field fFrames;
    private static Field fRides;
    private static Field fVehicles;
    private static Field fEquipment;
    private static Field fDimension;

    private ActorsApi() {}

    static synchronized boolean init() {
        if (tried) {
            return ok;
        }
        tried = true;
        try {
            ClassLoader cl = ActorsApi.class.getClassLoader();
            Class<?> main = Class.forName(B + "FlashbackActors", false, cl);
            Class<?> manager = Class.forName(B + "actor.ActorManager", false, cl);
            Class<?> actor = Class.forName(B + "actor.Actor", false, cl);
            Class<?> skins = Class.forName(B + "actor.ActorSkins", false, cl);
            Class<?> take = Class.forName(B + "take.ActorTake", false, cl);
            Class<?> frame = Class.forName(B + "take.ActorFrame", false, cl);
            Class<?> ride = Class.forName(B + "take.ActorRide", false, cl);
            Class<?> vframe = Class.forName(B + "take.ActorVehicleFrame", false, cl);
            Class<?> equip = Class.forName(B + "take.ActorEquip", false, cl);
            Class<?> pools = Class.forName(B + "skin.SkinPools", false, cl);
            Class<?> pool = Class.forName(B + "skin.SkinPools$Pool", false, cl);

            takeCtor = take.getConstructor(UUID.class, String.class, String.class, int.class);
            frameCtor = frame.getConstructor(double.class, double.class, double.class,
                    float.class, float.class, float.class, byte.class, byte.class);
            vehicleCtor = vframe.getConstructor(int.class, UUID.class, String.class,
                    double.class, double.class, double.class, float.class, float.class,
                    double.class, double.class, double.class,
                    float.class, float.class, float.class, float.class, boolean.class, boolean.class);
            equipCtor = equip.getConstructor(int.class, byte.class, String.class, int.class);
            rideMount = ride.getMethod("mount", int.class, String.class, UUID.class, int.class);
            packFlags = frame.getMethod("packFlags",
                    boolean.class, boolean.class, boolean.class, boolean.class, boolean.class);

            fActors = main.getField("ACTORS");
            fFrames = take.getField("frames");
            fRides = take.getField("rides");
            fVehicles = take.getField("vehicles");
            fEquipment = take.getField("equipment");
            fDimension = take.getField("dimension");

            managerAdd = manager.getMethod("add", take);
            save = main.getMethod("save", take);
            applyFile = skins.getMethod("applyFile", actor, String.class);

            scanPools = pools.getMethod("scan");
            poolName = pool.getMethod("name");
            poolSkins = pool.getMethod("skins");

            ok = true;
            HorseCrowdMod.LOG.info("Bound to Flashback Actors internals.");
        } catch (Throwable t) {
            ok = false;
            error = t.toString();
            HorseCrowdMod.LOG.warn("Could not bind to Flashback Actors internals; generation is disabled. "
                    + "This usually means the Actors version differs from 0.11.4.", t);
        }
        return ok;
    }

    // ---- skin pools -----------------------------------------------------------------

    /** Names of the skin pools Actors knows (the same ones its Crowds menu offers). */
    static List<String> poolNames() {
        List<String> out = new ArrayList<>();
        if (!init()) {
            return out;
        }
        try {
            for (Object pool : (List<?>) scanPools.invoke(null)) {
                out.add((String) poolName.invoke(pool));
            }
        } catch (Throwable t) {
            HorseCrowdMod.LOG.warn("Could not list skin pools.", t);
        }
        return out;
    }

    static List<String> poolSkins(String name) {
        List<String> out = new ArrayList<>();
        if (!init() || name == null || name.isEmpty()) {
            return out;
        }
        try {
            for (Object pool : (List<?>) scanPools.invoke(null)) {
                if (name.equals(poolName.invoke(pool))) {
                    for (Object skin : (List<?>) poolSkins.invoke(pool)) {
                        out.add(String.valueOf(skin));
                    }
                    break;
                }
            }
        } catch (Throwable t) {
            HorseCrowdMod.LOG.warn("Could not read skin pool " + name, t);
        }
        return out;
    }

    // ---- building a take ------------------------------------------------------------

    static Object newTake(UUID id, String name, int startTick, String dimension) throws ReflectiveOperationException {
        Object take = takeCtor.newInstance(id, name, "", startTick);
        fDimension.set(take, dimension);
        return take;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> list(Field f, Object take) throws ReflectiveOperationException {
        return (List<Object>) f.get(take);
    }

    static byte groundedFlags() {
        try {
            return (Byte) packFlags.invoke(null, false, false, true, false, false);
        } catch (Throwable t) {
            return 0;
        }
    }

    static void addFrame(Object take, double x, double y, double z, float yaw, byte flags)
            throws ReflectiveOperationException {
        list(fFrames, take).add(frameCtor.newInstance(x, y, z, yaw, 0f, yaw, (byte) 0, flags));
    }

    static void addVehicleFrame(Object take, int tick, UUID horse, String type,
                                double x, double y, double z, float yaw,
                                double vx, double vy, double vz) throws ReflectiveOperationException {
        list(fVehicles, take).add(vehicleCtor.newInstance(tick, horse, type, x, y, z, yaw, 0f,
                vx, vy, vz, 0f, 0f, 0f, 0f, false, false));
    }

    static void addMount(Object take, int tick, String type, UUID horse) throws ReflectiveOperationException {
        list(fRides, take).add(rideMount.invoke(null, tick, type, horse, 0));
    }

    static void addEquip(Object take, int tick, int slot, String itemId) throws ReflectiveOperationException {
        list(fEquipment, take).add(equipCtor.newInstance(tick, (byte) slot, itemId, 1));
    }

    // ---- registering ----------------------------------------------------------------

    /** Adds the take to the replay's actors and saves it. Must run on the replay server thread. */
    static Object register(Object take) throws ReflectiveOperationException {
        Object manager = fActors.get(null);
        Object actor = managerAdd.invoke(manager, take);
        save.invoke(null, take);
        return actor;
    }

    static void applySkin(Object actor, String skin) {
        try {
            applyFile.invoke(null, actor, skin);
        } catch (Throwable t) {
            HorseCrowdMod.warnOnce("skin", "Could not apply skin " + skin, t);
        }
    }
}
