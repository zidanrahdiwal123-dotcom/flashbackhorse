package dev.compat.horsecrowd;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.minecraft.world.phys.Vec3;

/** Everything the menu edits. One shared instance survives the menu being closed (route picking). */
final class CrowdSettings {

    static final CrowdSettings INSTANCE = new CrowdSettings();

    static final int MAX_COUNT = 400;

    /** Slot index = EquipmentSlot.ordinal(): 0 main hand, 1 off hand, 2 feet, 3 legs, 4 chest, 5 head. */
    static final int SLOTS = 6;

    int count = 20;
    Formation formation = Formation.BLOCK;
    double sideGap = 2.4;
    double rankGap = 3.2;
    int perRank = 5;
    Gait gait = Gait.TROT;
    double gallopSpeed = 12.0;
    double holdSeconds = 2.0;
    String horseType = HorseTypes.VANILLA;
    String skinPool = "";
    long seed = new Random().nextLong();
    boolean newSeedEachTime = true;

    final List<Vec3> route = new ArrayList<>();
    final String[] crowdGear = new String[SLOTS];
    final Map<Integer, String[]> memberGear = new HashMap<>();

    CrowdSettings copy() {
        CrowdSettings c = new CrowdSettings();
        c.count = count;
        c.formation = formation;
        c.sideGap = sideGap;
        c.rankGap = rankGap;
        c.perRank = perRank;
        c.gait = gait;
        c.gallopSpeed = gallopSpeed;
        c.holdSeconds = holdSeconds;
        c.horseType = horseType;
        c.skinPool = skinPool;
        c.seed = seed;
        c.newSeedEachTime = newSeedEachTime;
        c.route.addAll(route);
        System.arraycopy(crowdGear, 0, c.crowdGear, 0, SLOTS);
        for (Map.Entry<Integer, String[]> e : memberGear.entrySet()) {
            c.memberGear.put(e.getKey(), e.getValue().clone());
        }
        return c;
    }

    /** Item id for one member and slot: the member's own entry wins, otherwise the crowd's. Null = empty. */
    String gearFor(int member, int slot) {
        String[] own = memberGear.get(member);
        String id = own == null ? null : own[slot];
        if (id == null || id.isBlank()) {
            id = crowdGear[slot];
        }
        if (id == null || id.isBlank() || id.equalsIgnoreCase("none")) {
            return null;
        }
        return id.trim();
    }
}
