package com.anonymous.dyna.world;

import com.anonymous.dyna.Main;
import com.anonymous.dyna.gfx.BoxRenderer;
import com.anonymous.dyna.gfx.Skybox;
import com.anonymous.dyna.gfx.SphereRenderer;
import com.anonymous.dyna.gfx.TextureLoader;
import com.anonymous.dyna.sound.AudioManager;
import com.bulletphysics.collision.broadphase.DbvtBroadphase;
import com.bulletphysics.collision.broadphase.Dispatcher;
import com.bulletphysics.collision.dispatch.CollisionDispatcher;
import com.bulletphysics.collision.dispatch.CollisionFlags;
import com.bulletphysics.collision.dispatch.CollisionObject;
import com.bulletphysics.collision.dispatch.DefaultCollisionConfiguration;
import com.bulletphysics.collision.narrowphase.ManifoldPoint;
import com.bulletphysics.collision.narrowphase.PersistentManifold;
import com.bulletphysics.collision.shapes.CapsuleShape;
import com.bulletphysics.collision.shapes.CollisionShape;
import com.bulletphysics.collision.shapes.CompoundShape;
import com.bulletphysics.dynamics.DiscreteDynamicsWorld;
import com.bulletphysics.dynamics.RigidBody;
import com.bulletphysics.dynamics.RigidBodyConstructionInfo;
import com.bulletphysics.dynamics.constraintsolver.HingeConstraint;
import com.bulletphysics.dynamics.constraintsolver.Point2PointConstraint;
import com.bulletphysics.dynamics.constraintsolver.SequentialImpulseConstraintSolver;
import com.bulletphysics.linearmath.DefaultMotionState;
import com.bulletphysics.linearmath.Transform;
import com.bulletphysics.collision.dispatch.CollisionWorld;

import javax.vecmath.AxisAngle4f;
import javax.vecmath.Matrix3f;
import javax.vecmath.Quat4f;
import javax.vecmath.Vector3f;
import java.util.*;

import static org.lwjgl.opengl.GL11.*;

public class World {
    public static final float GRAVITY = 196.2f;          // studs/s^2
    private static final float FIXED_STEP = 1f / 120f;   // max physics sub-step

    public final List<PartAbstract> parts = new ArrayList<>();
    public final List<PartGroup> groups = new ArrayList<>();
    private final DiscreteDynamicsWorld dynamicsWorld;
    private final Random random = new Random();

    private RigidBody playerBody;
    private Point2PointConstraint playerPin;
    private PartAbstract playerPinTarget;

    private final Vector3f impulse = new Vector3f();
    private final Vector3f rel = new Vector3f();
    private final Transform tmpT = new Transform();
    private final Vector3f tmpV = new Vector3f();
    private final Matrix3f tmpM = new Matrix3f();

    private Skybox skybox;

    private static class Vel {
        final Vector3f lin = new Vector3f();
        final Vector3f ang = new Vector3f();
    }

    public World() {
        DefaultCollisionConfiguration config = new DefaultCollisionConfiguration();
        CollisionDispatcher dispatcher = new CollisionDispatcher(config);
        dynamicsWorld = new DiscreteDynamicsWorld(
                dispatcher, new DbvtBroadphase(), new SequentialImpulseConstraintSolver(), config);
        dynamicsWorld.setGravity(new Vector3f(0, -GRAVITY, 0));
        dynamicsWorld.getSolverInfo().numIterations = 80; // more iterations = steadier stacks
    }

    public DiscreteDynamicsWorld getPhysicsWorld(){
        return this.dynamicsWorld;
    }

    public void createDefaultWorld() {
        // baseplate with studs on top only
        Part base = box(0, -1, 0, 100, 20, 100, 0.2f, 0.35f, 0.2f, true);
        base.setSurface(Surface.STUDS, Face.TOP);
        add(base);

        Part slab = box(0, 10.1f, -20, 4, 2, 4, 0.8f, 0.3f, 0.2f, false);
        slab.setSurface(Surface.STUDS, Face.TOP, Face.BOTTOM);
        add(slab);

        Part cube = box(10, 12, 10, 4, 4, 4, 0.2f, 0.4f, 0.9f, false);
        cube.setAllSurfaces(Surface.STUDS);
        add(cube);

        SpherePart ball = ball(10, 12, -10, 2f, 1f, 0f, 0f, false);
        ball.setAllSurfaces(Surface.STUDS);
        add(ball);

        for(int i = 0; i < 20; i++){
            Part p = box(11, i, 14, 2, 1, 1, 1, 0, 0, false);
            add(p);
        }

        add(ball(10, 12, -10, 2f, 1f, 0f, 0f, false));
        add(ball(16, 12, -10, 1f, 0f, 1f, 0f, false));
        add(ball(-10, 14, -10, 3f, 0f, 0f, 1f, false));



        Part paddle = box(-30, 16, 0, 12, 1, 3, 0.8f, 0.2f, 0.8f, true);
        paddle.spin = new Spin(-120f).axis(0, 0, 1);
        add(paddle);

        Part plat = box(0, 10, 25, 8, 1, 8, 0.2f, 0.6f, 0.9f, true);
        plat.spin = new Spin(45f).pivotAt(plat, -1, -1, -1);
        add(plat);

        plat.spin.speed = 600;


        Part prev = null;
        for (int i = 0; i < 6; i++) {
            boolean even = i % 2 == 0;
            Part seg = box(-20, 10.05f + i * 2.05f, 20, 3, 2, 3,
                    even ? 0.9f : 0.2f, 0.3f, even ? 0.2f : 0.8f, false);
            seg.setSurface(Surface.STUDS, Face.TOP);
            add(seg);
            if (prev != null) pin(prev, seg);
            prev = seg;
        }
    }

    private Part box(float x, float y, float z, float w, float h, float d,
                     float r, float g, float b, boolean anchored) {
        Part p = new Part();
        p.x = x; p.y = y; p.z = z;
        p.width = w; p.height = h; p.depth = d;
        p.red = r; p.green = g; p.blue = b;
        p.anchored = anchored;
        return p;
    }

    private SpherePart ball(float x, float y, float z, float radius,
                            float r, float g, float b, boolean anchored) {
        SpherePart p = new SpherePart(radius);
        p.x = x; p.y = y; p.z = z;
        p.red = r; p.green = g; p.blue = b;
        p.anchored = anchored;
        return p;
    }

    // ---------------------------------------------------------------- bodies

    public void add(PartAbstract p) {
        parts.add(p);
        if (!p.cosmetic) createBody(p, null);
    }

    /** Anchoring/unanchoring at runtime. */
    public void setAnchored(PartAbstract p, boolean anchored) {
        if (p.anchored == anchored) return;
        p.anchored = anchored;
        rebuildBody(p);
    }

    /** Replace a part's Spin and rebuild its body so axis/pivot/pinned changes take effect. */
    public void setSpin(PartAbstract p, Spin spin) {
        p.spin = spin;
        rebuildBody(p);
    }

    public void setSpinEnabled(PartAbstract p, boolean enabled) {
        if (p.spin.enabled == enabled) return;
        p.spin.enabled = enabled;
        rebuildBody(p);
    }

    /** Call after editing axis, pivot or pinned on an existing Spin. (Speed never needs a rebuild.) */
    public void rebuildBody(PartAbstract p) {
        rebuildAround(Collections.singletonList(p));
    }

    public void pin(PartAbstract a, PartAbstract b) {
        if (a == b || !canPin(a) || !canPin(b)) return;
        if (!a.pins.add(b)) return;
        b.pins.add(a);
        rebuildAround(Arrays.asList(a, b));
    }

    public void unpin(PartAbstract a, PartAbstract b) {
        if (!a.pins.remove(b)) return;
        b.pins.remove(a);
        rebuildAround(Arrays.asList(a, b));
    }

    public void unpinAll(PartAbstract p) {
        if (p.pins.isEmpty()) return;
        List<PartAbstract> seeds = new ArrayList<>(p.pins);
        seeds.add(p);
        detachPins(p);
        rebuildAround(seeds);
    }

    private void detachPins(PartAbstract p) {
        for (PartAbstract q : new ArrayList<>(p.pins)) q.pins.remove(p);
        p.pins.clear();
    }

    private boolean canPin(PartAbstract p) {
        if (p.cosmetic) {
            System.err.println("Cosmetic parts have no physics body and can't be pinned.");
            return false;
        }
        if (p.spin.enabled) {
            System.err.println("Spinning parts can't be pinned yet (spin is ignored inside a group).");
            return false;
        }
        return parts.contains(p);
    }

    private static <T> Set<T> identitySet() {
        return Collections.newSetFromMap(new IdentityHashMap<>());
    }

    /**
     * Tears down the bodies of the seeds' whole pin groups, recomputes which parts are
     * still connected, and builds fresh bodies that keep each part's velocity.
     */
    private void rebuildAround(Collection<? extends PartAbstract> seeds) {
        syncPoses(); // make sure every part's pose is current

        // 1. everything whose body could change
        Set<PartAbstract> affected = identitySet();
        Deque<PartAbstract> todo = new ArrayDeque<>(seeds);
        while (!todo.isEmpty()) {
            PartAbstract p = todo.pop();
            if (!affected.add(p)) continue;
            if (p.group != null) todo.addAll(p.group.members);
            todo.addAll(p.pins);
        }

        // 2. remember velocities
        Map<PartAbstract, Vel> vels = new IdentityHashMap<>();
        for (PartAbstract p : affected) vels.put(p, velocityOf(p));

        // 3. tear down old bodies
        Set<PartGroup> oldGroups = identitySet();
        for (PartAbstract p : affected) {
            if (p.group != null) oldGroups.add(p.group);
            else destroySingle(p);
        }
        for (PartGroup g : oldGroups) {
            removeBody(g.body);
            groups.remove(g);
            for (PartAbstract m : g.members) { m.body = null; m.group = null; }
        }

        // 4. connected components -> new bodies
        Set<PartAbstract> seen = identitySet();
        for (PartAbstract start : affected) {
            if (!seen.add(start)) continue;
            List<PartAbstract> comp = new ArrayList<>();
            Deque<PartAbstract> queue = new ArrayDeque<>();
            queue.add(start);
            while (!queue.isEmpty()) {
                PartAbstract p = queue.poll();
                comp.add(p);
                for (PartAbstract n : p.pins) if (seen.add(n)) queue.add(n);
            }
            if (comp.size() == 1) createBody(start, vels.get(start));
            else createGroupBody(comp, vels);
        }
    }

    private Vel velocityOf(PartAbstract p) {
        Vel v = new Vel();
        if (p.body != null && p.body.getInvMass() != 0f) {
            Vector3f c = new Vector3f();
            p.body.getCenterOfMassPosition(c);
            Vector3f r = new Vector3f(p.x - c.x, p.y - c.y, p.z - c.z);
            p.body.getVelocityInLocalPoint(r, v.lin);
            p.body.getAngularVelocity(v.ang);
        }
        return v;
    }

    private void destroySingle(PartAbstract p) {
        if (p.hinge != null) {
            dynamicsWorld.removeConstraint(p.hinge);
            p.hinge = null;
        }
        if (p.body != null) {
            removeBody(p.body);
            p.body = null;
        }
    }

    private void removeBody(RigidBody b) {
        if (playerPin != null && playerPinTarget != null && playerPinTarget.body == b) unpinPlayer();
        dynamicsWorld.removeRigidBody(b);
    }

    private RigidBody newBody(float mass, Transform start, CollisionShape shape, Vector3f inertia, float angDamping) {
        RigidBodyConstructionInfo info =
                new RigidBodyConstructionInfo(mass, new DefaultMotionState(start), shape, inertia);
        info.friction = 0.5f;
        info.restitution = 0.1f;
        info.linearDamping = 0.01f;
        info.angularDamping = angDamping;
        return new RigidBody(info);
    }

    // ----------------------------------------------------------------- bodies

    private void createBody(PartAbstract p, Vel vel) {
        Spin s = p.spin;
        boolean kinematic = p.anchored && s.enabled;

        CollisionShape shape = p.createShape();
        float mass = p.anchored ? 0f : p.getMass();

        Vector3f inertia = new Vector3f(0, 0, 0);
        if (mass > 0f) shape.calculateLocalInertia(mass, inertia);

        Transform start = new Transform();
        start.setIdentity();
        p.writeRotation(start);
        start.origin.set(p.x, p.y, p.z);

        RigidBody body = newBody(mass, start, shape, inertia, (p instanceof SpherePart) ? 0.2f : 0.05f);
        body.setUserPointer(p);

        if (kinematic) {
            body.setCollisionFlags(body.getCollisionFlags() | CollisionFlags.KINEMATIC_OBJECT);
            body.setActivationState(CollisionObject.DISABLE_DEACTIVATION);
        }
        if (mass > 0f) {
            float minHalf = Math.min(p.width, Math.min(p.height, p.depth)) / 2f;
            body.setCcdMotionThreshold(minHalf);
            body.setCcdSweptSphereRadius(minHalf * 0.5f);
        }

        dynamicsWorld.addRigidBody(body);
        p.body = body;

        if (mass > 0f && vel != null) {
            body.setLinearVelocity(vel.lin);
            body.setAngularVelocity(vel.ang);
        }

        if (!s.enabled) return;

        Matrix3f r = new Matrix3f();
        p.readBasis(r);

        Vector3f pv = new Vector3f(s.pivotX, s.pivotY, s.pivotZ);
        r.transform(pv);
        s.worldPivotX = p.x + pv.x;
        s.worldPivotY = p.y + pv.y;
        s.worldPivotZ = p.z + pv.z;

        if (!p.anchored && s.pinned) {
            Vector3f axisLocal = new Vector3f();
            s.getAxis(axisLocal);
            Matrix3f rInv = new Matrix3f(r);
            rInv.transpose();
            rInv.transform(axisLocal);

            Vector3f pivotLocal = new Vector3f(s.pivotX, s.pivotY, s.pivotZ);
            p.hinge = new HingeConstraint(body, pivotLocal, axisLocal);
            dynamicsWorld.addConstraint(p.hinge, true);
        }
    }

    /** One compound body for a set of pinned parts. Static if any member is anchored. */
    private void createGroupBody(List<PartAbstract> comp, Map<PartAbstract, Vel> vels) {
        float mass = 0f, minPin = Float.MAX_VALUE, minHalf = Float.MAX_VALUE;
        boolean anchored = false;
        Vector3f com = new Vector3f();

        for (PartAbstract p : comp) {
            float m = p.getMass();
            mass += m;
            com.x += p.x * m; com.y += p.y * m; com.z += p.z * m;
            anchored |= p.anchored;
            minPin = Math.min(minPin, p.pinStrength);
            minHalf = Math.min(minHalf, Math.min(p.width, Math.min(p.height, p.depth)) / 2f);
        }
        com.scale(1f / mass);

        CompoundShape compound = new CompoundShape();
        float[][] inertiaTensor = new float[3][3];
        Vector3f linSum = new Vector3f(), angSum = new Vector3f();

        for (PartAbstract p : comp) {
            float m = p.getMass();
            Vector3f d = new Vector3f(p.x - com.x, p.y - com.y, p.z - com.z);
            p.groupLocalPos.set(d);
            p.readBasis(p.groupLocalRot);

            CollisionShape cs = p.createShape();
            Transform lt = new Transform();
            lt.setIdentity();
            lt.basis.set(p.groupLocalRot);
            lt.origin.set(d);
            compound.addChildShape(lt, cs);

            // inertia: rotate each part's own inertia into the group frame, then parallel-axis shift
            Vector3f li = new Vector3f();
            cs.calculateLocalInertia(m, li);
            float[] diag = {li.x, li.y, li.z};
            Matrix3f R = p.groupLocalRot;
            float[][] r = {{R.m00, R.m01, R.m02}, {R.m10, R.m11, R.m12}, {R.m20, R.m21, R.m22}};
            float[] dv = {d.x, d.y, d.z};
            float dd = d.lengthSquared();
            for (int a = 0; a < 3; a++) {
                for (int b = 0; b < 3; b++) {
                    float sum = 0f;
                    for (int k = 0; k < 3; k++) sum += r[a][k] * diag[k] * r[b][k];
                    inertiaTensor[a][b] += sum + m * ((a == b ? dd : 0f) - dv[a] * dv[b]);
                }
            }

            Vel v = vels.get(p);
            if (v != null) {
                linSum.x += v.lin.x * m; linSum.y += v.lin.y * m; linSum.z += v.lin.z * m;
                angSum.x += v.ang.x * m; angSum.y += v.ang.y * m; angSum.z += v.ang.z * m;
            }
        }

        float bodyMass = anchored ? 0f : mass;
        Vector3f inertia = new Vector3f(0, 0, 0);
        if (!anchored) {
            // only the diagonal is used, which is exact for symmetric builds
            inertia.set(Math.max(1e-3f, inertiaTensor[0][0]),
                    Math.max(1e-3f, inertiaTensor[1][1]),
                    Math.max(1e-3f, inertiaTensor[2][2]));
        }

        Transform start = new Transform();
        start.setIdentity();
        start.origin.set(com);

        RigidBody body = newBody(bodyMass, start, compound, inertia, 0.05f);
        if (!anchored) {
            body.setCcdMotionThreshold(minHalf);
            body.setCcdSweptSphereRadius(minHalf * 0.5f);
        }

        PartGroup g = new PartGroup();
        g.members.addAll(comp);
        g.body = body;
        g.mass = mass;
        g.breakSpeed = minPin;
        g.isStatic = anchored;
        body.setUserPointer(g);

        for (PartAbstract p : comp) { p.group = g; p.body = body; }
        groups.add(g);
        dynamicsWorld.addRigidBody(body);

        if (!anchored) {
            linSum.scale(1f / mass);
            angSum.scale(1f / mass);
            body.setLinearVelocity(linSum);
            body.setAngularVelocity(angSum);
        }
    }

    public RigidBody createPlayerBody(float x, float feetY, float z,
                                      float radius, float cylinderHeight, float mass) {
        CapsuleShape shape = new CapsuleShape(radius, cylinderHeight);
        Vector3f inertia = new Vector3f();
        shape.calculateLocalInertia(mass, inertia);

        Transform t = new Transform();
        t.setIdentity();
        t.origin.set(x, feetY + radius + cylinderHeight / 2f, z);

        RigidBodyConstructionInfo info =
                new RigidBodyConstructionInfo(mass, new DefaultMotionState(t), shape, inertia);
        info.friction = 0f;
        info.restitution = 0f;

        playerBody = new RigidBody(info);
        playerBody.setAngularFactor(0f);
        playerBody.setActivationState(CollisionObject.DISABLE_DEACTIVATION);
        dynamicsWorld.addRigidBody(playerBody);
        return playerBody;
    }

    // ------------------------------------------------------------- player pin

    /** Holds the player's body to a part (a seat, a vehicle). Released by unpinPlayer() or if that part's body is rebuilt. */
    public boolean pinPlayerTo(PartAbstract target) {
        if (playerBody == null || target == null || target.body == null) return false;
        unpinPlayer();

        Transform pt = new Transform();
        playerBody.getCenterOfMassTransform(pt);
        Transform bt = new Transform();
        target.body.getCenterOfMassTransform(bt);
        bt.inverse();
        Vector3f pivotInTarget = new Vector3f(pt.origin);
        bt.transform(pivotInTarget);

        playerPin = new Point2PointConstraint(playerBody, target.body, new Vector3f(0, 0, 0), pivotInTarget);
        dynamicsWorld.addConstraint(playerPin, true);
        playerPinTarget = target;
        return true;
    }

    public void unpinPlayer() {
        if (playerPin != null) {
            dynamicsWorld.removeConstraint(playerPin);
            playerPin = null;
            playerPinTarget = null;
        }
    }

    public boolean isPlayerPinned() {
        return playerPin != null;
    }

    /** The part a body belongs to (the first member for pinned groups). */
    public PartAbstract partOfBody(RigidBody b) {
        if (b == null) return null;
        Object o = b.getUserPointer();
        if (o instanceof PartAbstract p) return p;
        if (o instanceof PartGroup g && !g.members.isEmpty()) return g.members.get(0);
        return null;
    }

    public void destroyBody(PartAbstract p) {
        unpinAll(p);        // splits any pinned group first; no-op if p isn't pinned
        destroySingle(p);
    }

    public void remove(PartAbstract p) {
        if (!parts.contains(p)) return;
        destroyBody(p);
        parts.remove(p);
    }

    public void step(float deltaTime) {
        float dt = Math.min(deltaTime, 0.05f);
        int n = Math.max(1, (int) Math.ceil(dt / FIXED_STEP));
        float h = dt / n;

        for (int i = 0; i < n; i++) {
            for (PartAbstract p : parts) {
                if (!p.spin.enabled || p.body == null || p.group != null) continue;
                if (p.anchored) advanceSpinKinematic(p, h);
                else driveSpinDynamic(p, h);
            }
            dynamicsWorld.stepSimulation(h, 0, h);
            breakOnImpact();
        }
        syncPoses();
    }

    private void syncPoses() {
        for (PartAbstract p : parts) {
            if (!p.anchored && p.group == null) p.syncFromBody();
        }
        for (PartGroup g : groups) {
            if (g.isStatic) continue;
            g.body.getMotionState().getWorldTransform(tmpT);
            for (PartAbstract m : g.members) {
                tmpV.set(m.groupLocalPos);
                tmpT.basis.transform(tmpV);
                m.x = tmpT.origin.x + tmpV.x;
                m.y = tmpT.origin.y + tmpV.y;
                m.z = tmpT.origin.z + tmpV.z;
                tmpM.mul(tmpT.basis, m.groupLocalRot);
                m.writeBasis(tmpM);
            }
        }
    }

    /** Shatters any pinned group that took a hard hit (total contact impulse per unit mass above its breakSpeed). */
    private void breakOnImpact() {
        if (groups.isEmpty()) return;

        Map<PartGroup, Float> sums = null;
        Dispatcher d = dynamicsWorld.getDispatcher();
        for (int i = 0; i < d.getNumManifolds(); i++) {
            PersistentManifold m = d.getManifoldByIndexInternal(i);
            PartGroup g0 = dynamicGroupOf(m.getBody0());
            PartGroup g1 = dynamicGroupOf(m.getBody1());
            if (g0 == null && g1 == null) continue;

            float total = 0f;
            for (int j = 0; j < m.getNumContacts(); j++) {
                ManifoldPoint pt = m.getContactPoint(j);
                if (pt.getDistance() <= 0.05f) total += pt.appliedImpulse;
            }
            if (total <= 0f) continue;

            if (sums == null) sums = new IdentityHashMap<>();
            if (g0 != null) sums.merge(g0, total, Float::sum);
            if (g1 != null) sums.merge(g1, total, Float::sum);
        }
        if (sums == null) return;

        List<PartGroup> shatter = new ArrayList<>();
        for (Map.Entry<PartGroup, Float> e : sums.entrySet()) {
            PartGroup g = e.getKey();
            if (g.mass > 0f && e.getValue() / g.mass > g.breakSpeed) shatter.add(g);
        }
        for (PartGroup g : shatter) {
            List<PartAbstract> members = new ArrayList<>(g.members);
            for (PartAbstract p : members) p.pins.clear();
            rebuildAround(members);
        }
    }

    private PartGroup dynamicGroupOf(Object o) {
        if (o instanceof CollisionObject co && co.getUserPointer() instanceof PartGroup g && !g.isStatic) return g;
        return null;
    }

    private void advanceSpinKinematic(PartAbstract p, float dt) {
        Spin s = p.spin;
        if (s.speed == 0f) return;

        Vector3f axis = new Vector3f();
        s.getAxis(axis);
        float angle = (float) Math.toRadians(s.speed) * dt;

        Quat4f dq = new Quat4f();
        dq.set(new AxisAngle4f(axis.x, axis.y, axis.z, angle));
        Matrix3f d = new Matrix3f();
        d.set(dq);

        Vector3f r = new Vector3f(p.x - s.worldPivotX, p.y - s.worldPivotY, p.z - s.worldPivotZ);
        d.transform(r);
        p.x = s.worldPivotX + r.x;
        p.y = s.worldPivotY + r.y;
        p.z = s.worldPivotZ + r.z;

        Matrix3f cur = new Matrix3f();
        p.readBasis(cur);
        Matrix3f n = new Matrix3f();
        n.mul(d, cur);
        Quat4f q = new Quat4f();
        q.set(n);
        q.normalize();
        n.set(q);
        p.writeBasis(n);

        Transform t = new Transform();
        t.setIdentity();
        t.basis.set(n);
        t.origin.set(p.x, p.y, p.z);
        p.body.getMotionState().setWorldTransform(t); // Bullet derives the body's velocity from this pose change
    }

    private void driveSpinDynamic(PartAbstract p, float h) {
        Spin s = p.spin;
        float target = (float) Math.toRadians(s.speed);
        float mass = p.getMass();
        p.body.activate();

        if (p.hinge != null) {
            p.hinge.enableAngularMotor(true, target, s.strength * mass * h);
        } else {
            Vector3f axis = new Vector3f();
            s.getAxis(axis);

            Vector3f w = new Vector3f();
            p.body.getAngularVelocity(w);
            float current = w.dot(axis);

            float r = Math.max(p.width, Math.max(p.height, p.depth)) / 2f;
            float wanted = (target - current) * mass * r * r;
            float max = s.strength * mass * h;
            wanted = Math.max(-max, Math.min(max, wanted));

            axis.scale(wanted);
            p.body.applyTorqueImpulse(axis);
        }
    }

    // ----------------------------------------------------------------- ground

    public static class Ground {
        public boolean found;
        public float normalY;
        public RigidBody other;
        /** Contact point on the other body. */
        public final Vector3f point = new Vector3f();
        /** Velocity of that exact point (linear + spin), i.e. what the player's feet are standing on. */
        public final Vector3f velocity = new Vector3f();
    }

    public Ground findGroundContact(RigidBody who) {
        Ground g = new Ground();
        Dispatcher d = dynamicsWorld.getDispatcher();

        for (int i = 0; i < d.getNumManifolds(); i++) {
            PersistentManifold m = d.getManifoldByIndexInternal(i);
            Object b0 = m.getBody0(), b1 = m.getBody1();
            boolean isA = b0 == who, isB = b1 == who;
            if (!isA && !isB) continue;

            for (int j = 0; j < m.getNumContacts(); j++) {
                ManifoldPoint pt = m.getContactPoint(j);
                if (pt.getDistance() > 0.05f) continue;

                float ny = isA ? pt.normalWorldOnB.y : -pt.normalWorldOnB.y;
                if (ny > 0.3f && ny > g.normalY) {
                    g.found = true;
                    g.normalY = ny;
                    g.other = RigidBody.upcast((CollisionObject) (isA ? b1 : b0));
                    g.point.set(pt.positionWorldOnB);
                }
            }
        }

        if (g.found && g.other != null) {
            Vector3f c = new Vector3f();
            g.other.getCenterOfMassPosition(c);
            Vector3f r = new Vector3f();
            r.sub(g.point, c);
            g.other.getVelocityInLocalPoint(r, g.velocity);
        }
        return g;
    }

    /** Fraction (0..1) along from->to where the first solid thing is hit, or 1 if the path is clear. Ignores the player. */
    public float castRay(Vector3f from, Vector3f to) {
        CollisionWorld.ClosestRayResultCallback cb = new CollisionWorld.ClosestRayResultCallback(from, to) {
            @Override
            public float addSingleResult(CollisionWorld.LocalRayResult r, boolean normalInWorldSpace) {
                if (r.collisionObject == playerBody) return 1f;   // never hit yourself
                return super.addSingleResult(r, normalInWorldSpace);
            }
        };
        dynamicsWorld.rayTest(from, to, cb);
        return cb.hasHit() ? cb.closestHitFraction : 1f;
    }

    // -------------------------------------------------------------- explosions

    /**
     * Throws every unanchored part (and the player) away from the blast point.
     * deltaV is the speed change at the center of the blast, in studs/s, and fades out to 0 at radius.
     */
    /** Unit blast direction (with an upward bias) into 'dir'; returns the speed change at this point (0 outside the radius). */
    private float blastAt(float cx, float cy, float cz, float ex, float ey, float ez,
                          float radius, float deltaV, Vector3f dir) {
        float dx = cx - ex, dy = cy - ey, dz = cz - ez;
        float dist = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist > radius) return 0f;

        dy += dist * 0.5f;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4f) { dx = 0; dy = 1; dz = 0; len = 1; }
        dir.set(dx / len, dy / len, dz / len);
        return deltaV * (1f - dist / radius);
    }

    public void applyExplosion(float ex, float ey, float ez, float radius, float deltaV) {
        // 1. blow pinned parts off their pins
        List<PartAbstract> freed = new ArrayList<>();
        for (PartAbstract p : parts) {
            if (p.cosmetic || p.pins.isEmpty()) continue;
            if (blastAt(p.x, p.y, p.z, ex, ey, ez, radius, deltaV, impulse) > p.pinStrength) freed.add(p);
        }
        if (!freed.isEmpty()) {
            List<PartAbstract> seeds = new ArrayList<>(freed);
            for (PartAbstract p : freed) if (p.group != null) seeds.addAll(p.group.members);
            for (PartAbstract p : freed) detachPins(p);
            rebuildAround(seeds);
        }

        // 2. push everything
        Vector3f c = new Vector3f();
        for (PartAbstract p : parts) {
            if (p.cosmetic || p.body == null || p.body.getInvMass() == 0f) continue;

            float dv = blastAt(p.x, p.y, p.z, ex, ey, ez, radius, deltaV, impulse);
            if (dv <= 0f) continue;

            impulse.scale(p.getMass() * dv);
            p.body.getCenterOfMassPosition(c);
            float spin = Math.max(p.width, Math.max(p.height, p.depth)) * 0.4f;
            rel.set(p.x - c.x + rand(spin), p.y - c.y + rand(spin), p.z - c.z + rand(spin));
            p.body.activate();
            p.body.applyImpulse(impulse, rel);
        }

        if (playerBody != null) {
            playerBody.getCenterOfMassTransform(tmpT);
            float dv = blastAt(tmpT.origin.x, tmpT.origin.y, tmpT.origin.z, ex, ey, ez, radius, deltaV, impulse);
            if (dv > 0f) {
                if (dv > 20f) unpinPlayer();
                impulse.scale(dv / playerBody.getInvMass());
                playerBody.activate();
                playerBody.applyCentralImpulse(impulse);
            }
        }

        AudioManager.collideSound.play();
    }

    private float rand(float r) {
        return (random.nextFloat() * 2f - 1f) * r;
    }

    // ------------------------------------------------------------- rendering

    public void initGraphics() {
        skybox = new Skybox(
                TextureLoader.loadTexture("/skyleft.jpg"),
                TextureLoader.loadTexture("/skyright.jpg"),
                TextureLoader.loadTexture("/skyup.jpg"),
                TextureLoader.loadTexture("/skydown.jpg"),
                TextureLoader.loadTexture("/skyfront.jpg"),
                TextureLoader.loadTexture("/skyback.jpg")
        );
    }

    public void render() {
        skybox.render(Main.player.camera.x, Main.player.camera.y, Main.player.camera.z);

        for (PartAbstract p : parts) {
            if (p.hiddenFromLocalCamera) continue;

            glPushMatrix();
            glTranslatef(p.x, p.y, p.z);
            glMultMatrixf(p.rotation);
            glTranslatef(-p.x, -p.y, -p.z);

            if (p instanceof SpherePart s) SphereRenderer.render(s);
            else if (p instanceof Part box) BoxRenderer.render(box);

            glPopMatrix();
        }
    }
}