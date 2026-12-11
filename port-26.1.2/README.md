# Veil native Minecraft 26.1.2 port

Unofficial port of FoundryMC Veil 4.5.2 for Minecraft 26.1.2, NeoForge 26.1.2.122 and Java 25. The original LGPL license and creator attribution are preserved in LICENSES/UPSTREAM.md.

Build the complete common and NeoForge sources with Java 25:

```sh
./port-26.1.2/gradlew -p port-26.1.2 jar
```

Compile-time integration libraries belong in the ignored local dependency directory. The packaged artifact includes its GLSL processor and Molang compiler dependencies and licenses.

The production JAR passed isolated client verification of shader processing, native GPU resources, normal-buffer rendering, secondary-camera rendering and state restoration. Additional source checks covered skeleton rendering and Sodium/Iris integration with shaderpacks disabled. Validation uses disposable local worlds. Hardware GPU rendering, active Iris shaderpacks and prolonged multiplayer remain unverified.
