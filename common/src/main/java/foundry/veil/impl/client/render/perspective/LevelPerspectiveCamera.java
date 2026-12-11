package foundry.veil.impl.client.render.perspective;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionfc;
import org.joml.Vector3dc;
import org.joml.Vector3f;

import java.util.Objects;

@ApiStatus.Internal
public class LevelPerspectiveCamera extends Camera {

    private static final Vector3f EULER_ANGLES = new Vector3f();

    private float viewDistance;

    public void setup(Vector3dc position, @Nullable Entity cameraEntity, ClientLevel level, Quaternionfc orientation, float viewDistance) {
        this.setLevel(level);
        this.setEntity(cameraEntity != null?cameraEntity:Objects.requireNonNull(Minecraft.getInstance().player));
        super.update(net.minecraft.client.DeltaTracker.ONE);
        this.setPosition(position.x(), position.y(), position.z());
        orientation.getEulerAnglesYXZ(EULER_ANGLES);
        super.setRotation((float) (-EULER_ANGLES.y * 180 / Math.PI), (float) (EULER_ANGLES.x * 180 / Math.PI));
        this.rotation().set(orientation);
        ((Vector3f)this.forwardVector()).set(0.0F, 0.0F, -1.0F).rotate(orientation);
        ((Vector3f)this.upVector()).set(0.0F, 1.0F, 0.0F).rotate(orientation);
        ((Vector3f)this.leftVector()).set(-1.0F, 0.0F, 0.0F).rotate(orientation);
        this.viewDistance = viewDistance;
    }

    private final org.joml.Matrix4f veil$projection=new org.joml.Matrix4f(),veil$baseView=new org.joml.Matrix4f();
    private net.minecraft.client.renderer.culling.Frustum veil$frustum;
    public void setProjection(org.joml.Matrix4fc projection){setProjection(projection,new org.joml.Matrix4f());}
    public void setProjection(org.joml.Matrix4fc projection,org.joml.Matrix4fc baseView){
        veil$baseView.set(baseView);veil$projection.set(projection);veil$frustum=new net.minecraft.client.renderer.culling.Frustum(getViewRotationMatrix(new org.joml.Matrix4f()),veil$projection);
        var pos=position();veil$frustum.prepare(pos.x,pos.y,pos.z);
    }
    @Override public org.joml.Matrix4f getViewRotationMatrix(org.joml.Matrix4f dest){
        var camera=super.getViewRotationMatrix(new org.joml.Matrix4f());return dest.set(veil$baseView).mul(camera);
    }
    @Override public net.minecraft.client.renderer.culling.Frustum getCullFrustum(){return veil$frustum==null?super.getCullFrustum():veil$frustum;}
    @Override public void extractRenderState(net.minecraft.client.renderer.state.level.CameraRenderState state,float partial){
        super.extractRenderState(state,partial);state.projectionMatrix.set(veil$projection);state.cullFrustum.set(getCullFrustum());state.depthFar=viewDistance*16f;
    }

    // Force-render the local player
    @Override
    public boolean isDetached() {
        return true;
    }

    public float getRenderDistance() {
        return this.viewDistance;
    }
}
