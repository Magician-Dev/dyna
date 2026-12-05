package com.anonymous.dyna.world;

import com.bulletphysics.dynamics.RigidBody;

import java.util.ArrayList;
import java.util.List;

/** A set of pinned parts that share one rigid body. Created and destroyed by World. */
public class PartGroup {
    public final List<PartAbstract> members = new ArrayList<>();
    public RigidBody body;
    public float mass;
    /** Impact speed (studs/s) that shatters the group: the weakest member's pinStrength. */
    public float breakSpeed;
    public boolean isStatic;
}