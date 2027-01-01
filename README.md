# Tricklenet Planetary Radio 💦🌍📻 (Android)

`com.tricklenet.radio` — an unofficial native Android radio app by **Gorky Abrol (Immortal Beggar)**, inspired by [TERA](https://github.com/shinokada/tera) by Shinichi Okada (shinokada). Sister app to [Tricklenet Planetary Press](https://github.com/ImmortalBeggar/tricklenet-planetary-press) and [TARDIS](https://github.com/ImmortalBeggar/tardis).

Tricklenet Planetary Radio brings a lightweight, TERA-inspired radio experience to Android with a modern Jetpack Compose UI, tuned for slow/2G networks.

## Credits

- **Android app:** Gorky Abrol ( Immortal Beggar)
- **Original TERA (terminal radio) inspiration:** Shinichi Okada (shinokada) — https://github.com/shinokada/tera
- **Radio directory/streams metadata:** [Radio Browser](https://www.radio-browser.info/)

- **App repo / updates:** https://github.com/ImmortalBeggar/tricklenet-planetary-radio

This is an independent Android project inspired by TERA, not the official TERA terminal app.

## Features

- **5-Tab Layout (`Home · Search · Now · Doctor · Settings`)**:
  - **Now Playing Desk**: Full-screen player with artwork, live ICY track/artist telemetry, 64 dp Play/Pause, Next/Previous, playback mode cycle (`Serial` / `Repeat one` / `Loop` / `Shuffle`), volume/mute slider, sleep timer countdown, Share & Station Details; plus a compact mini player bar above the nav bar
  - **Doctor Diagnostics Tab**: Persistent rolling logs (`radio_log.txt`, All/Errors filter), live **Run diagnostics** probes (Radio Browser latency, GitHub broadcast reachability, network classification), Copy/Share report
- **Adaptive Icon**: Proper Android adaptive launcher icon (`drawable-*/ic_launcher_foreground.png` + gradient background + legacy mipmaps)
- **TARDIS-Grade Network Engine**: `DataMode` (`Auto (Smart)` / `Nano (2G)` / `Lean` / `Wi-Fi Rich`) via `ConnectivityManager`, artwork policies (`Off` / `Wi-Fi only` / `Always`), plus working **Experimental** toggles (**Mono downmix** & **Fast-start low buffer**)
- **Interactive Home-Screen Widget**: `RadioWidgetProvider` with direct **Play / Pause** service control, plus `ACTION_VIEW` deep-linking for audio/playlist links
- **Smart multi-keyword & fuzzy search + Pagination**: matches across name, tags, language, and country with a Preferred Quality slider (32–320+ kbps), low-bitrate priority in Low Data / Auto 2G mode, and **Load next page** (`offset`) pagination
- **Universal World Starter Library (`stations_preload.json`)**: 38 curated low-bitrate stations across 16 world languages (English, Hindi, Bangla, Punjabi, Spanish, French, German, Arabic, Portuguese, Italian, Japanese, Korean, Chinese, Russian, Turkish, Indonesian) + genres (`news`, `music`, `drama`, `talk`, `jazz`, `lofi`, `classical`, `rock`) + live Radio Browser fallback for any language/country on Earth
- **Custom stream URLs & list management**: add any `http://`/`https://` stream, remove individual recents, or clear lists
- **Station images**: asynchronous Coil loading (128 px cached, instant fallback icon)
- **Home-screen widget & stream deep-linking**: `RadioWidgetProvider` for quick status/launch and `ACTION_VIEW` support for opening audio/playlist links directly
- **I Feel Lucky / shuffle discovery** with auto-advance and no-repeat history
- **Favorites, recents, play counts, hidden stations**
- **Station details**: play, favorite, vote, copy stream URL, share (`ACTION_SEND`), open homepage, hide
- **Playback controls**: play/pause, stop, next/previous (shuffle), volume/mute, lock-screen & media notification controls
- **2G/low-data & Experimental mode**: smaller result limits, configurable buffer (50–200 MB), auto-reconnect, retry delay, sleep timer
- **Developer Broadcast & Community**: live `broadcast.json` banner, Telegram community link, and Diagnostics (Doctor) snapshot in Settings
- **Update checker**: checks GitHub Releases on launch, prefers signed release APKs, downloads to `Downloads` and opens Android's package installer (user-confirmed; never silent). *(Note: remove `REQUEST_INSTALL_PACKAGES` for Google Play builds.)*

## Build

```bash
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

Release signing reads `keystore.properties` (gitignored). Example:

```properties
storeFile=keystore/radio-release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

## License

MIT License. See [LICENSE](LICENSE).

- Copyright (c) 2026 Gorky Abrol (Immortal Beggar)
- Copyright (c) 2021-2026 Shinichi Okada (original TERA)
