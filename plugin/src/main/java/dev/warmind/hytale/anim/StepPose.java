package dev.warmind.hytale.anim;

import com.hypixel.hytale.protocol.MovementStates;

/**
 * Pose for a 1-block step-down stride: keep running, don't show the fall or jump pose. A player walking off a step
 * keeps the run cycle the whole way, so mobs do too.
 */
public final class StepPose {
    private StepPose() { }

    public static void apply(MovementStates ms) {
        ms.running = true; ms.walking = false; ms.sprinting = false;
        ms.idle = false; ms.horizontalIdle = false;
        ms.jumping = false; ms.falling = false; ms.fallingFar = false;
        ms.climbing = false; ms.mantling = false;
    }
}
