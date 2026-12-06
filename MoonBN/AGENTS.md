# Project notes

## Environment
- Java/JVM cannot start in the PolyDev sandbox (grsecurity/PaX: "Failed to mark memory page as executable") — **no local compilation or `runClient` here**. Verify builds on a normal machine (JDK 21 + Gradle 8.14+, `gradle wrapper` first — no wrapper is committed).
- Project is a Fabric mod for Minecraft 1.21.11 (Loom 1.14, Fabric Loader 0.18.1, Fabric API 0.141.3). `yarn_mappings=1.21.11+build.3` is unverified in README.

## Modules
- 3D world layer (`WorldDraw`) is currently a no-op for 1.21.11; ~12 modules are commented out in `FeatureManager` (Freecam, TargetEsp, ChinaHat, Breadcrumbs, SkeletonEsp, HealthEsp, OutlineEsp, NoHurtCam, BlockOverlay, ChunkBorders, OreEsp).
- New `SilentAim` module (category `SILENT`) redirects the left-click attack to a target in range/FOV via `SilentAimMixin` on `MinecraftClient.doAttack` (`require=0`). It targets armor stands by default for testing.
