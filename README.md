# LMCport

Standalone Android workspace for LMC XML import, parameter inspection, profile diagnostics, filter presets and preview rendering.

## Migration status

This branch establishes the independent Android app and extracts the LMC XML archive/parser, conservative parameter mapper, filter model, preview renderer and preset definitions from eMARK.

- Application ID: `com.lmcport.app`
- Minimum Android: API 29
- Compile SDK: 35
- Kotlin: 2.0.21
- Android Gradle Plugin: 8.7.3

The importer retains the original XML and a typed JSON snapshot. Unknown/proprietary parameters remain available for diagnostics and are not treated as executable camera controls. Camera hardware integration and the complete Studio dashboard are staged for subsequent migration and validation.
