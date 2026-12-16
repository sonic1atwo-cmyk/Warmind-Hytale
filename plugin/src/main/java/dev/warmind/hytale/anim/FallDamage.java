package dev.warmind.hytale.anim;

/**
 * Game-free fall damage for NPCs, the same formula as vanilla DamageSystems$FallDamageNPCs:
 * landing speed v above the world's min roll speed costs floor(maxHP/100 * ((0.58*(v-minRoll))^2 + 10)).
 * Vanilla reads v from the NPC's Velocity component at the landing tick, and in courses 4-5 that never fired
 * (8- and 12-block drops: 70/70 HP), so Warmind supplies v from the measured drop: v = sqrt(2 g h).
 */
public final class FallDamage {
    private FallDamage() { }

    public static double speed(double drop, double gravity) {
        return drop > 0 && gravity > 0 ? Math.sqrt(2 * gravity * drop) : 0;
    }

    /** Damage for a landing at this speed; 0 at or below the roll speed, NaN if inputs are unknown. */
    public static double damage(double speed, double minRoll, double maxHealth) {
        if (!(minRoll >= 0) || !(maxHealth > 0) || !Double.isFinite(speed)) return Double.NaN;
        if (speed <= minRoll) return 0;
        double k = 0.58 * (speed - minRoll);
        return Math.floor(maxHealth / 100.0 * (k * k + 10));
    }
}
