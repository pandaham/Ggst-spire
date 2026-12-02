# GGST RPG v0.6.0

Persona-inspired noncommercial RPG prototype. Archive: archive/deckbuilder-v0.4.0.

## Shared assets
Upload distribution-authorized files to app/src/main/assets/media/images, sfx or bgm through GitHub's Add file / Upload files. Use exact filenames listed in each folder README. No game code edits or manual manifest edits are needed. APK build generates bundled manifest; in-app update discovers repository assets and checks Git blob hashes before staging the offline cache. Individual files max 30 MB, total 120 MB, max 40 files. Asset-only updates use the same Update button even when game version is unchanged. Local media import removed. Original source files should be kept separately. Resource rollback is not yet implemented; content rollback does not revert resources.

## Game
Tutorial through first recruitment, farming, 1/10/100 recruitment, character detail tabs. Equipment slots are placeholders, and most unique passives are not implemented. Save key unchanged from v0.5.0.

## APK
Install latest successful GGST-RPG-v0.6.0-test build. v0.6.0 changes native code; initial APK replacement needed. Persistent signing is not configured; export save before uninstalling. Future HTML and media updates can use in-app Update; native changes need APK installation. Android build and on-device save/update testing remain required.
