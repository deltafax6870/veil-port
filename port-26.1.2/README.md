# Veil native Minecraft 26.1.2 port

Unofficial port of FoundryMC Veil 4.5.2 for Minecraft 26.1.2, NeoForge 26.1.2.122 and Java 25. The original LGPL license and creator attribution are preserved in LICENSES/UPSTREAM.md.

Build the complete common and NeoForge sources with Java 25:

```sh
./port-26.1.2/gradlew -p port-26.1.2 jar
```

Compile-time integration libraries belong in the ignored local dependency directory. The packaged artifact includes its GLSL processor and Molang compiler dependencies and licenses.

The production JAR passed isolated client verification of shader processing, native GPU resources, normal-buffer rendering, secondary-camera rendering and state restoration. Additional source checks covered skeleton rendering and Sodium/Iris integration with shaderpacks disabled. Validation uses disposable local worlds. Hardware GPU rendering, active Iris shaderpacks and prolonged multiplayer remain unverified.

## Allocation optimization

The perf1 candidate removes a stream pipeline and an internal read-only map wrapper from native draw binding. Public binding accessors remain read-only and the binding scope retains its exception-safe restoration. An isolated measurement on a genuine native render-pass context used 5000 warmup scopes followed by 10000 samples. Allocation fell from 1600432 bytes to 432 bytes for the sample batch, approximately 160 bytes saved per scope. This is a narrow allocation measurement, not an FPS or total RAM benchmark. Both runs passed 189 native GPU integration checks.

The optimized production JAR passed full packaged world rendering with Sodium, including real normal-buffer pixels and a second camera with exact primary-scene restoration. A paired packaged Sable/Veil run with Create, Sodium, Iris (shaderpacks disabled) and Jade also passed native physics, moving-structure/player collision, client meshes and owned-pool lifecycle checks.
