# Tricklenet Planetary Radio 💦🌍📻 (Android)

An unofficial native Android radio app by **Gorky Abrol (pen name: Immortal Beggar)**, inspired by [TERA](https://github.com/shinokada/tera) by Shinichi Okada (shinokada).

Tricklenet Planetary Radio brings a lightweight, TERA-inspired radio experience to Android with a modern Jetpack Compose UI, tuned for slow/2G networks.

## Credits

- **Android app:** Gorky Abrol (pen name: Immortal Beggar)
- **Original TERA (terminal radio) inspiration:** Shinichi Okada (shinokada) — https://github.com/shinokada/tera
- **Radio directory/streams metadata:** [Radio Browser](https://www.radio-browser.info/)

- **App repo / updates:** https://github.com/ImmortalBeggar/tricklenet-planetary-radio

This is an independent Android project inspired by TERA, not the official TERA terminal app.

## Features

- Radio Browser search (name/tag/language/country/state) and top stations
- I Feel Lucky / shuffle discovery with auto-advance and no-repeat history
- Favorites, recents, play counts, hidden stations
- Station details: play, favorite, vote, copy stream URL, open homepage, hide
- Playback controls: play/pause, stop, next/previous (shuffle), volume/mute
- 2G/low-data mode (default on): smaller result limits, no artwork loading, shorter timeouts
- Sleep timer, auto-reconnect, retry delay, buffer size
- Theme modes: Dark / AMOLED / Light
- Favorites export/import (JSON via clipboard)
- Update checker (opens GitHub release page; no silent self-install)

## Build

```bash
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

Release signing reads `keystore.properties` (gitignored). Example:

```properties
storeFile=keystore/tera-release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

## License

MIT License. See [LICENSE](LICENSE).

- Copyright (c) 2026 Gorky Abrol (Immortal Beggar)
- Copyright (c) 2021-2026 Shinichi Okada (original TERA)
