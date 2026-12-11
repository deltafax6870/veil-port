package foundry.veil.api.client.render.shader.uniform;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** A non-owning scalar GL uniform view. Setters upload immediately; the shader owns its lifetime. */
public interface UniformView extends AutoCloseable {
    String getName();
    void setLocation(int location);
    void set(int index, float value);
    void set(float value);
    void set(float x, float y);
    void set(float x, float y, float z);
    void set(float x, float y, float z, float w);
    void set(Vector3f value);
    void set(Vector4f value);
    void setSafe(float x, float y, float z, float w);
    void set(int value);
    void set(int x, int y);
    void set(int x, int y, int z);
    void set(int x, int y, int z, int w);
    void setSafe(int x, int y, int z, int w);
    void set(float[] values);
    void setMat2x2(float $$0, float $$1, float $$2, float $$3);
    void setMat2x3(float $$0, float $$1, float $$2, float $$3, float $$4, float $$5);
    void setMat2x4(float $$0, float $$1, float $$2, float $$3, float $$4, float $$5, float $$6, float $$7);
    void setMat3x2(float $$0, float $$1, float $$2, float $$3, float $$4, float $$5);
    void setMat3x3(float $$0, float $$1, float $$2, float $$3, float $$4, float $$5, float $$6, float $$7, float $$8);
    void setMat3x4(float $$0, float $$1, float $$2, float $$3, float $$4, float $$5, float $$6, float $$7, float $$8, float $$9, float $$10, float $$11);
    void setMat4x2(float $$0, float $$1, float $$2, float $$3, float $$4, float $$5, float $$6, float $$7);
    void setMat4x3(float $$0, float $$1, float $$2, float $$3, float $$4, float $$5, float $$6, float $$7, float $$8, float $$9, float $$10, float $$11);
    void setMat4x4(float $$0, float $$1, float $$2, float $$3, float $$4, float $$5, float $$6, float $$7, float $$8, float $$9, float $$10, float $$11, float $$12, float $$13, float $$14, float $$15);
    void set(Matrix3f value);
    void set(Matrix4f value);
    int getLocation();
    /** Values are already uploaded by setters. */
    default void upload() { }
    /** Closing a borrowed view never deletes its shader or uniform storage. */
    @Override default void close() { }
}
