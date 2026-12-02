# Turn-based RPG — planning

Development direction: Persona-inspired turn-based RPG. Title, setting, roster, combat rules and scope are not yet decided. Do not assume deckbuilding mechanics carry over.

## Archived prototype
GGST SPIRE v0.4.0 is preserved on `archive/deckbuilder-v0.4.0`. The existing game remains runnable on main until the new RPG design is agreed and a replacement is ready. No existing player data is deleted.

## Reusable infrastructure
- Android WebView wrapper and offline HTML assets
- Gradle and GitHub Actions APK build workflow
- Native save export/import infrastructure (new RPG must use a separate save key and schema)
- UI glossary and static battle layout concepts

## Outstanding technical work
Persistent APK signing and in-app updates are not implemented. Debug APK signatures may differ across builds. Export saves before uninstalling. New RPG game implementation and APK build are not yet started.

APK: Actions > Android APK > latest successful run > Artifacts. Existing APKs are the archived deckbuilder prototype, not the new RPG.
