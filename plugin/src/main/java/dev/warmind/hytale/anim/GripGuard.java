package dev.warmind.hytale.anim;

/**
 * Game-free rule: a mob hanging off a ledge can't swing at anyone. Owner 2026-12-17 ("fix the bug with it hitting
 * while climbing"). The courses14 telemetry had 6 hits landing during grips. Only direct hits from the gripping mob
 * are cancelled. Projectiles already in flight, other attackers, and fall or environment damage are untouched.
 */
public final class GripGuard {
    private GripGuard() { }

    /**
     * @param fromEntity       the damage source is an entity (EntitySource)
     * @param projectile       it's a ProjectileSource (an arrow fired before the grip still lands)
     * @param attackerGripping the attacking entity is mid-mantle right now
     */
    public static boolean cancel(boolean fromEntity, boolean projectile, boolean attackerGripping) {
        return fromEntity && !projectile && attackerGripping;
    }
}
