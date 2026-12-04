package com.anonymous.dyna.world;

import javax.vecmath.Vector3f;

/** One Spin per part; don't share an instance between parts. */
public class Spin {
    /** Master switch. Changing it at runtime: use World.setSpinEnabled(part, bool). */
    public boolean enabled = false;

    /** Degrees per second. The sign flips the direction. Safe to change at runtime. */
    public float speed = 0f;

    /** Rotation axis in world space (normalized automatically). */
    public float axisX = 0, axisY = 1, axisZ = 0;

    /** Pivot offset from the part's center, in the part's local space. (0,0,0) = center. */
    public float pivotX, pivotY, pivotZ;

    /** Unanchored parts only: true = hinged to the world at the pivot, false = free spinner. */
    public boolean pinned = true;

    /** Unanchored+pinned parts: how hard the motor pushes (higher = harder to slow by collisions). */
    public float strength = 10000f;

    /** Filled in by World when the body is built. Don't set by hand. */
    public float worldPivotX, worldPivotY, worldPivotZ;

    public Spin() {}

    public Spin(float degreesPerSecond) {
        this.enabled = true;
        this.speed = degreesPerSecond;
    }

    public Spin axis(float x, float y, float z) {
        axisX = x; axisY = y; axisZ = z;
        return this;
    }

    public Spin pivot(float x, float y, float z) {
        pivotX = x; pivotY = y; pivotZ = z;
        return this;
    }

    public Spin pivotCenter() {
        return pivot(0, 0, 0);
    }

    /** sx/sy/sz are -1, 0 or +1: which side of the part to pivot on, per axis. Set the part's size first. */
    public Spin pivotAt(PartAbstract p, int sx, int sy, int sz) {
        return pivot(sx * p.width / 2f, sy * p.height / 2f, sz * p.depth / 2f);
    }

    public Spin pinned(boolean pinned) {
        this.pinned = pinned;
        return this;
    }

    public void getAxis(Vector3f out) {
        out.set(axisX, axisY, axisZ);
        if (out.lengthSquared() < 1e-8f) out.set(0, 1, 0);
        else out.normalize();
    }
}