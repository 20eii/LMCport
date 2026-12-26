# LMCport

Standalone Android workspace for LMC XML import and inspection, camera-profile diagnostics, photo filter previews, and filter presets.

## Current migration branch

This branch separates the experimental LMC tools from eMARK while keeping the original eMARK camera and watermark workflow out of this standalone app.

### Available in this branch

- LMC Studio dashboard with editable photo-filter controls and presets.
- Photo selection, GPU-backed filter preview where supported, and a software fallback on older supported Android versions.
- Save filtered photos as JPEG files in `Pictures/LMCport`; the source image is not overwritten.
- Import LMC/SharedPreferences-style XML files.
- Preserve the original XML and a typed JSON parameter snapshot in app-private storage.
- Read-only parameter grouping, encoding diagnostics, and camera-profile inventory.
- Conservative mapping: only explicitly verified keys affect the LMCport photo filter. Unknown or proprietary values remain archived for inspection.

### Deliberately deferred

- Video filter pipeline and video export.
- Full camera hardware integration.
- Applying proprietary LMC processing parameters that have not been independently validated.

## Technical baseline

- Application ID: `com.lmcport.app`
- Minimum Android: API 29
- Compile SDK: 35
- Kotlin: 2.0.21
- Android Gradle Plugin: 8.7.3
- Java: 17

## Safety notes

Imported XML is treated as configuration data, not executable code. Profile-specific values are not silently copied from another camera profile. The XML source and JSON snapshot are stored in the app's private files directory; they are not automatically uploaded or shared.
