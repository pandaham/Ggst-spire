# GGST RPG v0.5.0

Unofficial noncommercial prototype. Main contains the Persona-inspired RPG; archive/deckbuilder-v0.4.0 preserves GGST SPIRE.

Install the latest successful APK. RPG uses separate Android package com.pandaham.ggstrpg and save key ggst.rpg.save.v1. Old deckbuilder app can remain installed. In-app Update checks main's index.html via HTTPS GitHub API, verifies the Git blob hash and version, asks before applying, retains previous content for rollback, and keeps the WebView origin stable. This is HTML content updating, not native APK self-installation. Only trusted repo maintainers should edit main. Increment const VERSION and UI version in index.html for content updates. Native changes still require APK installation. Persistent APK signing is not configured. Save backup covers game progress, not imported media.

Tutorial: Sol, Ky, Jack-O, four encounters and first recruit; repeatable currency dungeon, basic recruitment and duplicate ascension. Image/audio menu accepts local files without coding; files remain local, not uploaded to GitHub. Sol reference image must be selected locally; no original copyrighted art bundled. No paid currency. Temporary rules and balance.

APK: Actions > Android APK > latest successful run > Artifacts. Android build and on-device update/rollback must be verified.
