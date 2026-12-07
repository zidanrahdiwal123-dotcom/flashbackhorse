package dev.compat.horsecrowd;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.phys.Vec3;

/** A route as a polyline, measured along the ground (horizontal distance). */
final class PathModel {

    private final List<Vec3> pts = new ArrayList<>();
    private final double[] cum;
    final double length;

    PathModel(List<Vec3> raw) {
        for (Vec3 p : raw) {
            if (pts.isEmpty() || horizontal(pts.get(pts.size() - 1), p) > 0.5) {
                pts.add(p);
            }
        }
        cum = new double[pts.size()];
        for (int i = 1; i < pts.size(); i++) {
            cum[i] = cum[i - 1] + horizontal(pts.get(i - 1), pts.get(i));
        }
        length = pts.size() < 2 ? 0 : cum[pts.size() - 1];
    }

    boolean valid() {
        return pts.size() >= 2 && length > 1.0;
    }

    int points() {
        return pts.size();
    }

    private static double horizontal(Vec3 a, Vec3 b) {
        return Math.hypot(b.x - a.x, b.z - a.z);
    }

    private int segment(double s) {
        int lo = 0;
        int hi = pts.size() - 2;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (cum[mid] <= s) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return lo;
    }

    /** Position after travelling s blocks from the start (clamped to the route). */
    Vec3 at(double s) {
        s = Math.max(0, Math.min(length, s));
        int i = segment(s);
        double seg = cum[i + 1] - cum[i];
        double t = seg <= 1.0e-9 ? 0 : (s - cum[i]) / seg;
        Vec3 a = pts.get(i);
        Vec3 b = pts.get(i + 1);
        return new Vec3(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, a.z + (b.z - a.z) * t);
    }

    /** Horizontal unit direction of travel {x, z} at distance s. */
    double[] dir(double s) {
        s = Math.max(0, Math.min(length, s));
        int i = segment(s);
        Vec3 a = pts.get(i);
        Vec3 b = pts.get(i + 1);
        double dx = b.x - a.x;
        double dz = b.z - a.z;
        double len = Math.hypot(dx, dz);
        if (len < 1.0e-9) {
            return new double[] {0, 1};
        }
        return new double[] {dx / len, dz / len};
    }
}
