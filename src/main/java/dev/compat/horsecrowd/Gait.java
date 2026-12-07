package dev.compat.horsecrowd;

/** Gaits of Icy's Better Horses. Speeds are blocks per second; gallop is the horse's own top speed. */
enum Gait {
    WALK("Walk", 2.0),
    TROT("Trot", 4.4),
    CANTER("Canter", 6.8),
    GALLOP("Gallop", -1);

    final String label;
    private final double speed;

    Gait(String label, double speed) {
        this.label = label;
        this.speed = speed;
    }

    double speed(double gallopSpeed) {
        return this == GALLOP ? gallopSpeed : speed;
    }
}
