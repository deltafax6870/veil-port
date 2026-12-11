package foundry.veil.api.client.render.shader.program;

/** The live GL program identity shared by shader owners and rendering context selection. */
@FunctionalInterface
public interface ProgramHandle { int getProgram(); }
