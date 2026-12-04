package com.anonymous.dyna.world;

/** Part-local faces. FRONT is -Z, so a part facing the default camera yaw shows its FRONT. */
public enum Face {
    TOP,      // +Y
    BOTTOM,   // -Y
    FRONT,    // -Z
    BACK,     // +Z
    LEFT,     // -X
    RIGHT     // +X
}