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
import com.bulletphysics.collision.dispatch.CollisionObject;
import com.bulletphysics.collision.dispatch.DefaultCollisionConfiguration;
import com.bulletphysics.collision.narrowphase.ManifoldPoint;
import com.bulletphysics.collision.narrowphase.PersistentManifold;
import com.bulletphysics.collision.shapes.CapsuleShape;
import com.bulletphysics.collision.shapes.CollisionShape;
import com.bulletphysics.dynamics.DiscreteDynamicsWorld;
import com.bulletphysics.dynamics.RigidBody;
import com.bulletphysics.dynamics.RigidBodyConstructionInfo;
import com.bulletphysics.dynamics.constraintsolver.SequentialImpulseConstraintSolver;
import com.bulletphysics.linearmath.DefaultMotionState;
import com.bulletphysics.linearmath.Transform;

import com.bulletphysics.collision.dispatch.CollisionFlags;
import com.bulletphysics.dynamics.constraintsolver.HingeConstraint;
import javax.vecmath.AxisAngle4f;
import javax.vecmath.Matrix3f;
import javax.vecmath.Quat4f;

import javax.vecmath.Vector3f;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.lwjgl.opengl.GL11.*;

public class World {
    public static final float GRAVITY = 196.2f;          // studs/s^2
    private static final float FIXED_STEP = 1f / 120f;   // high gravity wants small steps

    private final List<PartAbstract> parts = new ArrayList<>();
    private final DiscreteDynamicsWorld dynamicsWorld;
    private final Random random = new Random();

    private RigidBody playerBody;
    private final Vector3f impulse = new Vector3f();
    private final Vector3f rel = new Vector3f();

    private Skybox skybox;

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

        add(ball(10, 12, -10, 2f, 1f, 0f, 0f, false));
        add(ball(16, 12, -10, 1f, 0f, 1f, 0f, false));
        add(ball(-10, 14, -10, 3f, 0f, 0f, 1f, false));

        Part blade = box(30, 11, 0, 20, 0.5f, 2, 0.9f, 0.9f, 0.1f, true);
        blade.spin = new Spin(10f).axis(0, 1, 0).pivotAt(blade, -1, 0, 0);
        add(blade);

        Part paddle = box(-30, 16, 0, 12, 1, 3, 0.8f, 0.2f, 0.8f, true);
        paddle.spin = new Spin(-120f).axis(0, 0, 1);
        add(paddle);

        Part plat = box(0, 10, 25, 8, 1, 8, 0.2f, 0.6f, 0.9f, true);
        plat.spin = new Spin(45f).pivotAt(plat, -1, -1, -1);
        add(plat);

        blade.spin.speed = 1200f;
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
        createBody(p);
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
        destroyBody(p);
        createBody(p);
    }

    public void destroyBody(PartAbstract p) {
        if (p.hinge != null) {
            dynamicsWorld.removeConstraint(p.hinge);
            p.hinge = null;
        }
        if (p.body != null) {
            dynamicsWorld.removeRigidBody(p.body);
            p.body = null;
        }
    }

    public void remove(PartAbstract p){
        destroyBody(p);

        if(!parts.contains(p)) return;

        parts.remove(p);
    }

    private void createBody(PartAbstract p) {
        Spin s = p.spin;
        boolean kinematic = p.anchored && s.enabled;   // scripted motion that still pushes things

        CollisionShape shape = p.createShape();
        float mass = p.anchored ? 0f : p.getMass();

        Vector3f inertia = new Vector3f(0, 0, 0);
        if (mass > 0f) shape.calculateLocalInertia(mass, inertia);

        Transform start = new Transform();
        start.setIdentity();
        p.writeRotation(start);
        start.origin.set(p.x, p.y, p.z);

        RigidBodyConstructionInfo info =
                new RigidBodyConstructionInfo(mass, new DefaultMotionState(start), shape, inertia);
        info.friction = 0.5f;
        info.restitution = 0.1f;
        info.linearDamping = 0.01f;
        info.angularDamping = (p instanceof SpherePart) ? 0.2f : 0.05f;

        RigidBody body = new RigidBody(info);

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

        if (!s.enabled) return;

        Matrix3f r = new Matrix3f();
        p.readBasis(r);

        // The pivot as a fixed point in the world (a pure spin never moves it)
        Vector3f pv = new Vector3f(s.pivotX, s.pivotY, s.pivotZ);
        r.transform(pv);
        s.worldPivotX = p.x + pv.x;
        s.worldPivotY = p.y + pv.y;
        s.worldPivotZ = p.z + pv.z;

        if (!p.anchored && s.pinned) {
            // hinge to the world, expressed in the part's own local space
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

    public void step(float deltaTime) {
        float dt = Math.min(deltaTime, 0.05f);

        for (PartAbstract p : parts) {
            if (!p.spin.enabled || p.body == null) continue;
            if (p.anchored) advanceSpinKinematic(p, dt);
            else driveSpinDynamic(p, dt);
        }

        dynamicsWorld.stepSimulation(dt, 10, FIXED_STEP);

        for (PartAbstract p : parts) {
            if (!p.anchored) p.syncFromBody();
        }
    }

    /** Anchored spinner: rotate the part about its fixed world pivot and hand the new pose to Bullet. */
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

        // swing the center around the pivot
        Vector3f rel = new Vector3f(p.x - s.worldPivotX, p.y - s.worldPivotY, p.z - s.worldPivotZ);
        d.transform(rel);
        p.x = s.worldPivotX + rel.x;
        p.y = s.worldPivotY + rel.y;
        p.z = s.worldPivotZ + rel.z;

        // turn the orientation; going through a quaternion keeps it from drifting out of shape
        Matrix3f r = new Matrix3f();
        p.readBasis(r);
        Matrix3f n = new Matrix3f();
        n.mul(d, r);
        Quat4f q = new Quat4f();
        q.set(n);
        q.normalize();
        n.set(q);
        p.writeBasis(n);

        Transform t = new Transform();
        t.setIdentity();
        t.basis.set(n);
        t.origin.set(p.x, p.y, p.z);
        p.body.getMotionState().setWorldTransform(t);  // Bullet derives the body's velocity from this change
    }

    /** Unanchored spinner: a torque-limited motor, so contacts can still stop it. */
    private void driveSpinDynamic(PartAbstract p, float dt) {
        Spin s = p.spin;
        float target = (float) Math.toRadians(s.speed);
        float mass = p.getMass();
        p.body.activate();

        if (p.hinge != null) {
            // Bullet's limit is an impulse PER SOLVER STEP, so torque * fixed step
            p.hinge.enableAngularMotor(true, target, s.strength * mass * FIXED_STEP);
        } else {
            // free spinner: push the angular velocity toward the target, but never harder than the limit
            Vector3f axis = new Vector3f();
            s.getAxis(axis);

            Vector3f w = new Vector3f();
            p.body.getAngularVelocity(w);
            float current = w.dot(axis);

            float r = Math.max(p.width, Math.max(p.height, p.depth)) / 2f;
            float wanted = (target - current) * mass * r * r;   // rough angular impulse needed
            float max = s.strength * mass * dt;
            wanted = Math.max(-max, Math.min(max, wanted));

            axis.scale(wanted);
            p.body.applyTorqueImpulse(axis);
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
        info.friction = 0f;      // friction is handled in Player so walls don't "grab" you
        info.restitution = 0f;

        playerBody = new RigidBody(info);
        playerBody.setAngularFactor(0f);   // never tips over
        playerBody.setActivationState(CollisionObject.DISABLE_DEACTIVATION);
        dynamicsWorld.addRigidBody(playerBody);
        return playerBody;
    }

    // ------------------------------------------------------------ simulation

    public static class Ground {
        public boolean found;
        public float normalY;
        public RigidBody other;
    }

    /** Looks through this step's contacts for something underneath the given body. */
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

                // normalWorldOnB points from B toward A
                float ny = isA ? pt.normalWorldOnB.y : -pt.normalWorldOnB.y;
                if (ny > 0.3f && ny > g.normalY) {
                    g.found = true;
                    g.normalY = ny;
                    g.other = RigidBody.upcast((CollisionObject) (isA ? b1 : b0));
                }
            }
        }
        return g;
    }

    /**
     * Throws every unanchored part (and the player) away from the blast point.
     * deltaV is the speed change at the center of the blast, in studs/s, and fades out to 0 at radius.
     */
    public void applyExplosion(float ex, float ey, float ez, float radius, float deltaV) {
        for (PartAbstract p : parts) {
            if (p.anchored || p.body == null) continue;
            float spin = Math.max(p.width, Math.max(p.height, p.depth)) * 0.4f;
            blast(p.body, p.getMass(), p.x, p.y, p.z, spin, ex, ey, ez, radius, deltaV);
        }
        if (playerBody != null) {
            Transform t = new Transform();
            playerBody.getCenterOfMassTransform(t);
            blast(playerBody, 1f / playerBody.getInvMass(), t.origin.x, t.origin.y, t.origin.z, 0f, ex, ey, ez, radius, deltaV);
        }

        AudioManager.collideSound.play();
    }

    private void blast(RigidBody b, float mass, float cx, float cy, float cz, float spinRadius, float ex, float ey, float ez, float radius, float deltaV) {
        float dx = cx - ex, dy = cy - ey, dz = cz - ez;
        float dist = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist > radius) return;

        dy += dist * 0.5f; // bias upward, like a real blast kicking things off the ground
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-4f) { dx = 0; dy = 1; dz = 0; len = 1; }

        float mag = mass * deltaV * (1f - dist / radius) / len;
        impulse.set(dx * mag, dy * mag, dz * mag);

        b.activate();
        if (spinRadius > 0f) {
            // hitting off-center is what makes parts tumble
            rel.set(rand(spinRadius), rand(spinRadius), rand(spinRadius));
            b.applyImpulse(impulse, rel);
        } else {
            b.applyCentralImpulse(impulse);
        }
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

            /*if(p.y < -100){
                remove(p);
                return;
            }*/

            glPushMatrix();
            // rotate about the part's own center; the renderers still draw at world coordinates
            glTranslatef(p.x, p.y, p.z);
            glMultMatrixf(p.rotation);
            glTranslatef(-p.x, -p.y, -p.z);

            if (p instanceof SpherePart s) SphereRenderer.render(s);
            else if (p instanceof Part box) BoxRenderer.render(box);

            glPopMatrix();
        }
    }
}