package dev.warmind.hytale.test;

/**
 * Which yaw puts a course ladder flat against its wall. Assumes the default ladder model (yaw 0) sits against a wall
 * on +Z; each other side is a quarter turn. If live play shows another convention, /warmind test ladderyaw adds an
 * offset to every ladder (it doesn't change which ladders differ from each other).
 */
public final class LadderFacing {
    private LadderFacing() { }

    /** Wall flags: is there a solid block at +X, -X, +Z, -Z of the ladder? First match wins. */
    public static int yaw(boolean wallPlusX, boolean wallMinusX, boolean wallPlusZ, boolean wallMinusZ) {
        if (wallPlusZ) return 0;
        if (wallPlusX) return 90;
        if (wallMinusZ) return 180;
        if (wallMinusX) return 270;
        return 0;
    }
}
