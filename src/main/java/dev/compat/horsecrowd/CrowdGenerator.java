package dev.compat.horsecrowd;

import java.util.List;
import java.util.Random;
import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Builds one Flashback Actors take per rider: the rider's path, a mount event, the horse's motion
 * (which Actors turns into a spawned horse) and the chosen equipment, then registers it as an actor.
 */
final class CrowdGenerator {

    private static final double MAX_TURN_PER_TICK = 5.0;
    private static final double LOOK_AHEAD = 4.0;
    private static final double MAX_Y_STEP = 0.4;

    private CrowdGenerator() {}

    /** Starts a build. Returns an error message, or null when the build was started. */
    static String start(CrowdSettings settings) {
        if (!ActorsApi.init()) {
            return "Flashback Actors internals not found: " + ActorsApi.error;
        }
        MinecraftServer server = ReplayApi.server();
        if (server == null) {
            return "Open a replay first.";
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return "No world is loaded.";
        }
        PathModel path = new PathModel(settings.route);
        if (!path.valid()) {
            return "Pick a route with at least two points first.";
        }
        CrowdSettings snapshot = settings.copy();
        if (settings.newSeedEachTime) {
            settings.seed = new Random().nextLong();
        }
        ResourceKey<Level> dimensionKey = mc.level.dimension();
        String dimension = dimensionKey.location().toString();
        server.execute(() -> new Job(server, snapshot, path, dimensionKey, dimension).begin());
        return null;
    }

    private static void say(String message) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.player != null) {
                mc.player.displayClientMessage(Component.literal("[Horse Crowd] " + message), false);
            }
        });
    }

    private static double yawOf(double[] dir) {
        return Math.toDegrees(Math.atan2(-dir[0], dir[1]));
    }

    private static double wrap(double angle) {
        while (angle > 180) {
            angle -= 360;
        }
        while (angle < -180) {
            angle += 360;
        }
        return angle;
    }

    private static final class Job {
        private final MinecraftServer server;
        private final CrowdSettings s;
        private final PathModel path;
        private final ResourceKey<Level> dimensionKey;
        private final String dimension;

        private ServerLevel level;
        private int startTick;
        private int ticks;
        private double[] refX;
        private double[] refY;
        private double[] refZ;
        private double[] refYaw;
        private double[][] layout;
        private Random rnd;
        private List<String> skins;
        private List<String> breeds;
        private int next;
        private long startedAt;

        Job(MinecraftServer server, CrowdSettings s, PathModel path, ResourceKey<Level> dimensionKey,
            String dimension) {
            this.server = server;
            this.s = s;
            this.path = path;
            this.dimensionKey = dimensionKey;
            this.dimension = dimension;
        }

        void begin() {
            try {
                level = server.getLevel(dimensionKey);
                if (level == null) {
                    say("The replay does not have this dimension loaded.");
                    return;
                }
                startTick = ReplayApi.tick(server);
                double speed = Math.max(0.5, s.gait.speed(s.gallopSpeed));
                int hold = (int) Math.round(Math.max(0, s.holdSeconds) * 20);
                ticks = (int) Math.ceil(path.length / speed * 20.0) + hold + 1;
                buildReference(speed);
                layout = s.formation.layout(s.count, s.sideGap, s.rankGap, s.perRank, s.seed);
                rnd = new Random(s.seed);
                skins = ActorsApi.poolSkins(s.skinPool);
                breeds = HorseTypes.breeds();
                startedAt = System.currentTimeMillis();
                say("Building " + s.count + " riders (" + ticks + " ticks each)...");
                step();
            } catch (Throwable t) {
                HorseCrowdMod.LOG.warn("Horse crowd generation failed to start", t);
                say("Generation failed: " + t);
            }
        }

        /** The point that travels along the route, and its smoothed heading, for every tick. */
        private void buildReference(double speed) {
            refX = new double[ticks];
            refY = new double[ticks];
            refZ = new double[ticks];
            refYaw = new double[ticks];
            double heading = yawOf(path.dir(0));
            for (int t = 0; t < ticks; t++) {
                double travelled = Math.min(path.length, speed * t / 20.0);
                Vec3 p = path.at(travelled);
                if (t > 0) {
                    double target = yawOf(path.dir(Math.min(path.length, travelled + LOOK_AHEAD)));
                    double diff = wrap(target - heading);
                    heading += Math.max(-MAX_TURN_PER_TICK, Math.min(MAX_TURN_PER_TICK, diff));
                }
                refX[t] = p.x;
                refY[t] = p.y;
                refZ[t] = p.z;
                refYaw[t] = heading;
            }
        }

        void step() {
            try {
                long deadline = System.nanoTime() + 30_000_000L;
                do {
                    buildMember(next);
                    next++;
                } while (next < s.count && System.nanoTime() < deadline);
                if (next < s.count) {
                    server.execute(this::step);
                    return;
                }
                long seconds = (System.currentTimeMillis() - startedAt) / 1000;
                say("Done: " + s.count + " riders added in " + seconds + " s. Find them in the Actors list.");
            } catch (Throwable t) {
                HorseCrowdMod.LOG.warn("Horse crowd generation failed", t);
                say("Generation failed after " + next + " riders: " + t);
            }
        }

        private String pickType() {
            if (s.horseType.equals(HorseTypes.RANDOM_BREED)) {
                return breeds.isEmpty() ? HorseTypes.VANILLA : breeds.get(rnd.nextInt(breeds.size()));
            }
            return s.horseType;
        }

        private double groundY(double x, double z, double fallback) {
            int bx = Mth.floor(x);
            int bz = Mth.floor(z);
            if (!level.hasChunk(bx >> 4, bz >> 4)) {
                return fallback;
            }
            int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
            return h <= level.getMinBuildHeight() ? fallback : h;
        }

        private void buildMember(int i) throws ReflectiveOperationException {
            UUID horseId = UUID.randomUUID();
            String type = pickType();
            Object take = ActorsApi.newTake(UUID.randomUUID(), "Rider " + (i + 1), startTick, dimension);
            double forward = layout[i][0];
            double right = layout[i][1];
            byte flags = ActorsApi.groundedFlags();

            double px = 0;
            double py = 0;
            double pz = 0;
            for (int t = 0; t < ticks; t++) {
                double yawRad = Math.toRadians(refYaw[t]);
                double x = refX[t] - Math.sin(yawRad) * forward - Math.cos(yawRad) * right;
                double z = refZ[t] + Math.cos(yawRad) * forward - Math.sin(yawRad) * right;
                double target = groundY(x, z, refY[t]);
                double y = t == 0 ? target : py + Math.max(-MAX_Y_STEP, Math.min(MAX_Y_STEP, target - py));
                double vx = t == 0 ? 0 : x - px;
                double vy = t == 0 ? 0 : y - py;
                double vz = t == 0 ? 0 : z - pz;
                float yaw = (float) refYaw[t];
                ActorsApi.addFrame(take, x, y, z, yaw, flags);
                ActorsApi.addVehicleFrame(take, startTick + t, horseId, type, x, y, z, yaw, vx, vy, vz);
                px = x;
                py = y;
                pz = z;
            }
            ActorsApi.addMount(take, startTick, type, horseId);
            for (int slot = 0; slot < CrowdSettings.SLOTS; slot++) {
                String item = s.gearFor(i, slot);
                if (item != null) {
                    ActorsApi.addEquip(take, startTick, slot, item);
                }
            }
            Object actor = ActorsApi.register(take);
            if (!skins.isEmpty()) {
                ActorsApi.applySkin(actor, skins.get(rnd.nextInt(skins.size())));
            }
        }
    }
}
