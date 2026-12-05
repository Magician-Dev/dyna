package com.anonymous.dyna.world;

import com.bulletphysics.collision.shapes.CollisionShape;
import com.bulletphysics.dynamics.RigidBody;
import com.bulletphysics.dynamics.constraintsolver.HingeConstraint;
import com.bulletphysics.linearmath.Transform;

import javax.vecmath.Matrix3f;
import javax.vecmath.Vector3f;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

public abstract class PartAbstract {
    public float x, y, z;
    public float width, height, depth;
    public float red, green, blue;

    public boolean anchored;
    public float density = 0.7f;

    public Spin spin = new Spin();

    public RigidBody body;          // for pinned parts this is the shared group body
    public HingeConstraint hinge;   // only for unanchored, pinned-to-world, spinning parts

    // ---- pinning
    /** Parts rigidly joined to this one (see World.pin). */
    public final Set<PartAbstract> pins = Collections.newSetFromMap(new IdentityHashMap<>());
    /** Max speed change (studs/s) from a blast this part's pins survive. Float.MAX_VALUE = unbreakable. */
    public float pinStrength = 25f;
    public PartGroup group;
    public final Vector3f groupLocalPos = new Vector3f();
    public final Matrix3f groupLocalRot = new Matrix3f();

    // ---- player body parts
    /** No physics body at all: pose is driven from outside (the player's body parts). */
    public boolean cosmetic;
    /** Skipped by the local camera's render pass. */
    public boolean hiddenFromLocalCamera;

    /** Column-major 4x4 rotation matrix, ready for glMultMatrixf. */
    public final float[] rotation = {
            1, 0, 0, 0,
            0, 1, 0, 0,
            0, 0, 1, 0,
            0, 0, 0, 1
    };

    /** One surface per face, indexed by Face.ordinal(). */
    public final Surface[] surfaces = new Surface[Face.values().length];
    { Arrays.fill(surfaces, Surface.PLAIN); }

    public PartAbstract setSurface(Surface s, Face... faces) {
        for (Face f : faces) surfaces[f.ordinal()] = s;
        return this;
    }

    public PartAbstract setAllSurfaces(Surface s) {
        Arrays.fill(surfaces, s);
        return this;
    }

    public Surface getSurface(Face f) { return surfaces[f.ordinal()]; }

    public boolean hasSurface(Surface s) {
        for (Surface x : surfaces) if (x == s) return true;
        return false;
    }

    public abstract CollisionShape createShape();
    public abstract float volume();

    public float getMass() {
        return Math.max(0.1f, volume() * density);
    }

    private static final Transform TMP = new Transform();

    /** Copies position and rotation out of this part's own body (not used for pinned parts). */
    public void syncFromBody() {
        if (body == null) return;
        body.getMotionState().getWorldTransform(TMP);
        x = TMP.origin.x;
        y = TMP.origin.y;
        z = TMP.origin.z;
        writeBasis(TMP.basis);
    }

    public void writeRotation(Transform t) { readBasis(t.basis); }

    public void readBasis(Matrix3f m) {
        m.m00 = rotation[0]; m.m10 = rotation[1]; m.m20 = rotation[2];
        m.m01 = rotation[4]; m.m11 = rotation[5]; m.m21 = rotation[6];
        m.m02 = rotation[8]; m.m12 = rotation[9]; m.m22 = rotation[10];
    }

    public void writeBasis(Matrix3f m) {
        rotation[0] = m.m00; rotation[1] = m.m10; rotation[2]  = m.m20;
        rotation[4] = m.m01; rotation[5] = m.m11; rotation[6]  = m.m21;
        rotation[8] = m.m02; rotation[9] = m.m12; rotation[10] = m.m22;
    }
}