package dev.compat.horsecrowd;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Cavalry formations. layout() returns, for every rider, {forward, right} offsets in blocks from the
 * reference point that travels along the route. Forward is the direction of travel.
 */
enum Formation {
    BLOCK("Ranks (block)"),
    LINE("Line abreast"),
    COLUMN("Column"),
    WEDGE("Wedge (triangle)"),
    INVERTED_WEDGE("Inverted wedge"),
    ECHELON_LEFT("Echelon left"),
    ECHELON_RIGHT("Echelon right"),
    HOLLOW_SQUARE("Hollow square"),
    CIRCLE("Circle"),
    SKIRMISH("Skirmish (loose)");

    final String label;

    Formation(String label) {
        this.label = label;
    }

    double[][] layout(int n, double side, double rank, int perRank, long seed) {
        double[][] out = new double[n][2];
        switch (this) {
            case LINE -> {
                for (int i = 0; i < n; i++) {
                    out[i][0] = 0;
                    out[i][1] = (i - (n - 1) / 2.0) * side;
                }
            }
            case COLUMN -> grid(out, n, Math.max(1, Math.min(perRank, 4)), side, rank);
            case BLOCK -> grid(out, n, Math.max(1, perRank), side, rank);
            case WEDGE -> wedge(out, n, side, rank, false);
            case INVERTED_WEDGE -> wedge(out, n, side, rank, true);
            case ECHELON_LEFT -> echelon(out, n, side, rank, -1);
            case ECHELON_RIGHT -> echelon(out, n, side, rank, 1);
            case HOLLOW_SQUARE -> square(out, n, side, rank);
            case CIRCLE -> circle(out, n, side);
            case SKIRMISH -> skirmish(out, n, side, rank, seed);
        }
        return out;
    }

    private static void grid(double[][] out, int n, int width, double side, double rank) {
        for (int i = 0; i < n; i++) {
            int row = i / width;
            int col = i % width;
            int inRow = Math.min(width, n - row * width);
            out[i][0] = -row * rank;
            out[i][1] = (col - (inRow - 1) / 2.0) * side;
        }
    }

    private static void wedge(double[][] out, int n, double side, double rank, boolean inverted) {
        int placed = 0;
        int row = 0;
        while (placed < n) {
            int count = Math.min(row + 1, n - placed);
            for (int c = 0; c < count; c++) {
                out[placed][0] = -row * rank;
                out[placed][1] = (c - (count - 1) / 2.0) * side;
                placed++;
            }
            row++;
        }
        if (inverted) {
            int rows = row;
            for (int i = 0; i < n; i++) {
                out[i][0] = -(rows - 1) * rank - out[i][0];
            }
        }
    }

    private static void echelon(double[][] out, int n, double side, double rank, int dir) {
        double meanRight = 0;
        for (int i = 0; i < n; i++) {
            out[i][0] = -i * rank * 0.8;
            out[i][1] = dir * i * side * 0.9;
            meanRight += out[i][1];
        }
        meanRight /= Math.max(1, n);
        for (int i = 0; i < n; i++) {
            out[i][1] -= meanRight;
        }
    }

    private static void square(double[][] out, int n, double side, double rank) {
        int k = 2;
        while (4 * (k - 1) < n) {
            k++;
        }
        List<int[]> ring = new ArrayList<>();
        for (int x = 0; x < k; x++) {
            ring.add(new int[] {x, 0});
        }
        for (int z = 1; z < k; z++) {
            ring.add(new int[] {k - 1, z});
        }
        for (int x = k - 2; x >= 0; x--) {
            ring.add(new int[] {x, k - 1});
        }
        for (int z = k - 2; z >= 1; z--) {
            ring.add(new int[] {0, z});
        }
        for (int i = 0; i < n; i++) {
            int[] cell = ring.get((int) ((long) i * ring.size() / n));
            out[i][0] = ((k - 1) / 2.0 - cell[1]) * rank;
            out[i][1] = (cell[0] - (k - 1) / 2.0) * side;
        }
    }

    private static void circle(double[][] out, int n, double side) {
        double radius = Math.max(side, n * side / (2 * Math.PI));
        for (int i = 0; i < n; i++) {
            double angle = 2 * Math.PI * i / n;
            out[i][0] = radius * Math.cos(angle);
            out[i][1] = radius * Math.sin(angle);
        }
    }

    private static void skirmish(double[][] out, int n, double side, double rank, long seed) {
        Random rnd = new Random(seed ^ 0x5DEECE66DL);
        double half = Math.max(side * 2, Math.sqrt(n) * Math.max(side, rank) * 0.9);
        double minDist = Math.min(side, rank) * 0.8;
        for (int i = 0; i < n; i++) {
            double bestF = 0;
            double bestR = 0;
            for (int attempt = 0; attempt < 30; attempt++) {
                double f = -rnd.nextDouble() * half * 2;
                double r = (rnd.nextDouble() * 2 - 1) * half;
                bestF = f;
                bestR = r;
                boolean clear = true;
                for (int j = 0; j < i; j++) {
                    double df = out[j][0] - f;
                    double dr = out[j][1] - r;
                    if (df * df + dr * dr < minDist * minDist) {
                        clear = false;
                        break;
                    }
                }
                if (clear) {
                    break;
                }
            }
            out[i][0] = bestF;
            out[i][1] = bestR;
        }
    }
}
