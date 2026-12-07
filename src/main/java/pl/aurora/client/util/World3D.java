package pl.aurora.client.util;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Kontekst renderowania 3D przekazywany modułom. */
public final class World3D {
    public final WorldRenderContext ctx;
    public final Camera camera;
    public final Vec3d cam;
    public final Matrix4f view;
    public final float delta;
    /** wektory kamery w świecie: prawo, góra, patrzenie */
    public final Vector3f right, up, look;

    public World3D(WorldRenderContext ctx) {
        this.ctx = ctx;
        this.camera = ctx.camera();
        this.cam = camera.getPos();
        this.view = new Matrix4f(ctx.positionMatrix());
        this.delta = ctx.tickCounter().getTickDelta(false);

        float yaw = (float) Math.toRadians(camera.getYaw());
        float pitch = (float) Math.toRadians(camera.getPitch());
        look = new Vector3f((float) (-Math.sin(yaw) * Math.cos(pitch)), (float) -Math.sin(pitch), (float) (Math.cos(yaw) * Math.cos(pitch)));
        right = new Vector3f((float) -Math.cos(yaw), 0, (float) -Math.sin(yaw));
        up = new Vector3f(right).cross(look);
    }

    /** macierz przesunięta do punktu w świecie (osie świata) */
    public MatrixStack at(double x, double y, double z) {
        MatrixStack ms = new MatrixStack();
        ms.multiplyPositionMatrix(view);
        ms.translate(x - cam.x, y - cam.y, z - cam.z);
        return ms;
    }

    /** macierz w punkcie, obrócona przodem do kamery: X = prawo ekranu, Y = góra ekranu */
    public MatrixStack billboard(double x, double y, double z) {
        MatrixStack ms = at(x, y, z);
        Vector3f back = new Vector3f(look).negate();
        ms.multiplyPositionMatrix(new Matrix4f(
                right.x, right.y, right.z, 0,
                up.x, up.y, up.z, 0,
                back.x, back.y, back.z, 0,
                0, 0, 0, 1));
        return ms;
    }

    /** macierz podążająca za kamerą (np. niebo) */
    public MatrixStack sky() {
        MatrixStack ms = new MatrixStack();
        ms.multiplyPositionMatrix(view);
        return ms;
    }
}
