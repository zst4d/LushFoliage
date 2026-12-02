# LushFoliage Branch Baseline and 26.3 Toolchain

Branch: `fabric-26.3`
Checked: 2026-12-01

## Repository reality

The branch name indicates the intended target, but its current build files are still the legacy source baseline:

- `gradle.properties` declares `minecraft_version=1.12.2`.
- It declares Forge `14.23.5.2860`, ForgeGradle, stable 1.12 mappings, FancyGradle, FermiumBooter and legacy compatibility dependencies.
- Source remains under `src/main/java/betterfoliage` and imports Forge/FML and 1.12.2 Minecraft APIs.
- Therefore this branch does not currently compile as a Fabric 26.3 mod. The audit documents are preparatory work only.

Do not treat the branch name, README label or prior audit wording as proof that the build has already been migrated.

## Verified 26.3 development baseline

Fabric's September 15, 2026 release guide initially recommended Loom 1.17, Gradle 9.6.0 and Loader 0.19.5. The current official Fabric Example Mod branch for 26.3 has since moved forward and is a better template for a new project:

- Minecraft 26.3
- Fabric Loader 0.20.1
- Fabric Loom plugin `net.fabricmc.fabric-loom` 1.19-SNAPSHOT
- Gradle wrapper 9.8.2
- Java 25 compile/runtime target
- Mojang's unobfuscated names; no Yarn/Intermediary mappings dependency
- Fabric API 0.167.0+26.3 in the example template; 0.168.0+26.3 was listed as the latest 26.3 release on the date this audit was checked

The Fabric API 26.3 branch contains the model-loading API and renderer API/Indigo modules. Fabric API's metadata requires Java 25 or newer for 26.3.

References:
- Fabric 26.3 porting notes: https://www.fabricmc.net/2026/09/15/263.html
- Fabric API 26.3 release/module list: https://github.com/FabricMC/fabric-api/tree/26.3
- Fabric API release listing: https://github.com/FabricMC/fabric-api/releases

## Renderer path to validate

The modern direction is the Fabric model-loading and renderer extension path, with feature geometry emitted during chunk mesh building. Fabric's documented renderer model path supports model modification during loading and custom quad emission; the 26.3 Fabric API branch includes the relevant modules.

However, the precise 26.3 method signatures and renderer lifecycle must be verified against the resolved 26.3 mappings and dependencies in the new project before implementing. Do not copy an older FabricBakedModel tutorial verbatim; the game and rendering APIs have changed substantially.

Sodium lists Minecraft 26.3 support. Its current integration should be tested through the target-version Fabric renderer compatibility surface first. Do not assume Sodium internals are stable or add a hard Sodium dependency.

## Required baseline migration

1. Create a clean Fabric 26.3 build configuration using Loom 1.17 and the target Java/Gradle requirements.
2. Replace legacy mod metadata and entrypoints with Fabric metadata and client initialization.
3. Remove Forge/FML, ForgeGradle, FancyGradle, FermiumBooter and old compatibility dependencies from the new build.
4. Move or recreate source under appropriate common/client source sets; this mod is client-rendering focused.
5. Add a minimal launchable mod with no feature hooks.
6. Add resource reload and model-loading integration in isolation.
7. Implement one small static feature as a vertical slice and test in vanilla and Sodium before scaling.

## Stop condition

Do not begin feature-by-feature renderer implementation until a clean checkout can build and launch on Minecraft 26.3 with Fabric, and the target renderer hook is confirmed in the actual resolved API. This prevents old 1.12 assumptions from leaking into the rewrite.
