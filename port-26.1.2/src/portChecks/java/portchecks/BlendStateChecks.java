package portchecks;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import foundry.veil.api.client.render.shader.program.ShaderBlendMode;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL14C.*;
import static org.lwjgl.opengl.GL20C.*;

final class BlendStateChecks {
    private static int checks;
    private static void check(boolean valid,String message) {checks++;if(!valid)throw new AssertionError(message);}
    static int run() {
        RenderSystem.initRenderThread();
        for(var source:SourceFactor.values()) {
            var encoded=ShaderBlendMode.SOURCE_FACTOR_CODEC.encodeStart(JsonOps.INSTANCE,source).getOrThrow();
            check(ShaderBlendMode.SOURCE_FACTOR_CODEC.parse(JsonOps.INSTANCE,encoded).getOrThrow()==source,"Native source factors must retain the serialized enum names");
        }
        for(var destination:DestFactor.values()) {
            var encoded=ShaderBlendMode.DESTINATION_FACTOR_CODEC.encodeStart(JsonOps.INSTANCE,destination).getOrThrow();
            check(ShaderBlendMode.DESTINATION_FACTOR_CODEC.parse(JsonOps.INSTANCE,encoded).getOrThrow()==destination,"Native destination factors must retain serialized enum names");
        }
        var defaults=ShaderBlendMode.CODEC.parse(JsonOps.INSTANCE,JsonParser.parseString("{}")).getOrThrow();
        var custom=ShaderBlendMode.CODEC.parse(JsonOps.INSTANCE,JsonParser.parseString("{\"func\":\"subtract\",\"alphafunc\":\"max\",\"srcrgb\":\"src_alpha\",\"dstrgb\":\"one_minus_src_alpha\",\"srcalpha\":\"one\",\"dstalpha\":\"zero\"}")).getOrThrow();
        custom.apply();
        check(glGetInteger(GL_BLEND_EQUATION_RGB)==GL_FUNC_SUBTRACT,"Custom color blend equation must reach OpenGL");
        check(glGetInteger(GL_BLEND_EQUATION_ALPHA)==GL_MAX,"Independent alpha blend equation must reach OpenGL");
        check(glGetInteger(GL_BLEND_SRC_RGB)==GL_SRC_ALPHA && glGetInteger(GL_BLEND_DST_RGB)==GL_ONE_MINUS_SRC_ALPHA,"Native color factors must map to the intended GL factors");
        check(glGetInteger(GL_BLEND_SRC_ALPHA)==GL_ONE && glGetInteger(GL_BLEND_DST_ALPHA)==GL_ZERO,"Native alpha factors must remain independent");
        defaults.apply();
        check(glGetInteger(GL_BLEND_EQUATION_RGB)==GL_FUNC_ADD && glGetInteger(GL_BLEND_EQUATION_ALPHA)==GL_FUNC_ADD,"Applying default blend mode after a custom mode must restore additive equations");
        check(glGetInteger(GL_BLEND_SRC_RGB)==GL_ONE && glGetInteger(GL_BLEND_DST_RGB)==GL_ZERO,"Default blend factors must restore replacement blending");
        check(ShaderBlendMode.CODEC.parse(JsonOps.INSTANCE,JsonParser.parseString("{\"srcrgb\":\"invalid\"}")).error().isPresent(),"Invalid blend factors must be rejected");
        check(glGetError()==GL_NO_ERROR,"Native blend-state checks must not leave GL errors");
        return checks;
    }
}
