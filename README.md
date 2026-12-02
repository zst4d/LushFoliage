# LushFoliage

A modern Fabric rewrite of RLFoliage / BetterFoliage, targeting Minecraft 26.3.

## Current status

The `fabric-26.3` branch is rebuilding the project from a clean client-side Fabric baseline. The old 1.12.2 Forge implementation remains in the repository as an audit/reference source and is excluded from the new build while systems are rewritten.

- Minecraft: 26.3
- Loader: Fabric
- Java: 25
- Required runtime dependency: Fabric API
- Optional renderer compatibility target: Sodium

The renderer integration and feature implementations are not yet complete. See `AUDIT.md`, `MODERN_REWRITE_PLAN.md`, and the feature-specific audit documents for the current design and parity plan.

## Build

Use a Java 25 JDK and the included Gradle wrapper:

```sh
./gradlew build
```

The build is also run by GitHub Actions on pushes and pull requests.

## Credits

- [RLFoliage](https://github.com/fonnymunkey/RLFoliage) by fonnymunkey
- [BetterFoliage](https://github.com/octarine-noise/BetterFoliage) by octarine-noise

## License

This repository currently carries the MIT license in `LICENSE`. Review attribution and asset provenance before redistributing legacy assets or code in releases.
