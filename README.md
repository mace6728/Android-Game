# Campus Rush

A final project built with Kotlin and Jetpack Compose. It pays tribute to **Supply Line** on Whitehouse Arcade (a sort-the-conveyor-belt game),
but **borrows only the gameplay**: the theme, text and sounds are original. Parcels and items around campus need to reach the right place. The art is **pixel style**: items and icons are 16x16 sprites drawn for this project, and buttons and panels use the CC0 Kenney Pixel UI Pack (see "Assets and licenses" at the end).

The app ships in Traditional Chinese and English and is being prepared for Google Play as `io.github.mace6728.campusrush`.

## How to play

Items fall down the conveyor belt. Tap a destination at the bottom of the screen to send the item **closest to the red line** (the one on the yellow card) to the right place.

| Items | Destination |
|---|---|
| Book, notes, pencil, textbook, ruler, eraser, calculator, library card | Library (studying and writing) |
| Noodles, rice ball, burger, apple, bubble tea, bento box, pizza, donut | Cafeteria (things you eat) |
| Soccer ball, music, basketball, paint palette, shuttlecock, volleyball, baseball glove, chess piece | Clubs (club gear you can't keep in a dorm) |
| Bed, shirt, laundry, toy, pillow, alarm clock, toothbrush, slippers | Dorm (daily living) |

- Sorting an item wrong, or letting it fall past the line, costs 1 life (most levels give 3). The run ends when the lives run out.

### Two modes

- **Campaign** (the main mode): 12 levels, each with its own **goal and rules**, so it's not just "the same thing, faster". A clear earns 1–3 stars depending on lives lost (no lives lost = 3 stars). Each level unlocks the next, and stars and progress are saved on the device.
  **Items unlock gradually**: each destination starts with 2 items and later levels add more (3 at level 3, 4 at level 5, up to all 8 at level 12). Clearing a level previews the items the next level adds, and the **Item guide** on the start screen shows every item's destination and which ones are still locked.
- **Endless**: opens once every item is unlocked (reach level 12). Play until the lives run out. Every 10 correct sorts raises the level (level 1 has 2 destinations, level 2 has 3, level 3 and up have 4, and speed and spawn rate rise each level). Scores go on the leaderboards.
  Endless also has **special items**: **gold items** (with a star badge) are worth 3× points; **bombs** belong nowhere and explode if tapped, costing a life, so the right move is to leave them alone and let them fall past the line (no life lost).
  From level 3, odd levels draw a **level theme** (Supply Rush, Bomb Alert, Golden Hour, Express Run); even levels are normal so players can breathe. Campaign levels set their own rules and never use special items or themes.

### Level design

| Level | Goal | What's special |
|---|---|---|
| 1 Orientation Day | Sort 8 correctly | Only Library and Cafeteria, an easy start |
| 2 Club Fair | Sort 12 correctly | Clubs join |
| 3 Dorm Move-in | Sort 12 correctly | No Library; Dorm joins instead |
| 4 Everyone's Here | 8 correct in a row | All four destinations; breaking the streak resets it |
| 5 Library Closed | Sort 15 correctly | Books and stationery **go to the Dorm** (redirect rule) |
| 6 Midterm Week | Survive 40 seconds | Only two destinations, but items pour in |
| 7 Flawless Delivery | Sort 10 correctly | Only **1 life** |
| 8 Musical Bins | Sort 16 correctly | Every 4 correct sorts, **the bins swap places** |
| 9 Foggy Morning | Sort 15 correctly | **Fog**: items near the top only show a "?" |
| 10 Think Backwards | 15 correct in a row | Two bins only: food goes to Clubs, books go to the Dorm |
| 11 Campus Festival | Reach 450 points | Fast, and combo multipliers are the way to score |
| 12 Graduation Day | Survive 60 seconds | Fast, and the bins swap places |

There are four goal types (sort N correctly / survive N seconds / N in a row / reach N points) and four rules (redirect, bin swap, fog, single life), which can be combined freely.
All levels live in `Levels.all` in `game/Levels.kt`; adding a level is one more `LevelDef(...)` line.
Unit tests check that every level is well-formed and that a player who makes no mistakes can clear it with 3 stars.

## Core features (assignment requirements)

- Start screen, play screen, and game over screen (with "Play again" and "Main menu")
- Pause (the pause button at top right, the back key, and automatically when the app goes to the background)
- Settings: sound, vibration, screen shake, wrong-answer hint, difficulty, language (Traditional Chinese / English), and clearing leaderboards and campaign progress

## Original features (at least three)

1. **Combo multiplier**: consecutive correct sorts build a combo; every 5 adds +1 to the multiplier, up to ×5. A wrong sort or a miss resets it.
2. **Skills**: every 6 correct sorts alternately grants "Freeze" (the belt stops for 4 seconds) or "Clear" (removes every item on the belt, +5 points each). Up to 3 of each can be stored.
3. **Leaderboards and campaign progress**: the top 5 Endless scores per difficulty are saved on the device (SharedPreferences), and the game over screen shows a new record. Campaign stars and unlocks are saved locally too. With Firebase configured, Endless scores also go to a **global leaderboard** (Firestore, anonymous sign-in, system-generated player names).
4. **Original music, sound effects + haptics**: a looping background track and 15 sound effects, all synthesized by this project's own script (`docs/audio/gen_audio.py`, no outside samples, so no licensing concerns). Music pauses when the app goes to the background, and wrong sorts vibrate. Music, sound effects and vibration can each be turned off in Settings.
5. **Sort feedback animations**: on a correct sort the item flies into the bin, the bin bounces and a `+points` label floats up. On a wrong sort the item bounces back, the bin shakes and flashes red, the screen shakes, a `-1` heart floats up, and the correct bin lights up to show where the item should have gone. The engine only records what was sorted, where, and whether it was right (`GameState.lastSort`); all animation lives in the UI layer.
6. **Special items and level themes**: so levels aren't just "a bit faster". Gold items are a reward on top of the risk (×3 points), and bombs reverse the habit of tapping, forcing players to look before they tap. From level 3, odd levels draw a theme: **Supply Rush** (denser items), **Bomb Alert** (frequent bombs), **Golden Hour** (lots of gold items), **Express Run** (only two destinations, but faster). Themes never repeat back to back, and the belt takes on the theme's color with a banner. All rules are in `GameEngine` (`LevelTheme`, `nextTheme`); the screen only draws.
7. **Settings and bilingual UI**: Settings covers sound, vibration, screen shake, wrong-answer hint and difficulty (Easy / Normal / Hard, which changes belt speed and spawn rate). Language switches instantly between Traditional Chinese and English without a restart. All text is in `strings.xml` (`values/` for Chinese, `values-en/` for English), settings are stored in SharedPreferences, and the first launch follows the system language.
8. **Accessibility (TalkBack)**: every tappable element has a role and a description (buttons, switches, radio buttons). The belt is a single TalkBack node that reads only the front item and re-reads when the next item takes its place.
   Score, best score and remaining lives are combined into one sentence; each bin says "send the front item here". Touch targets are at least 48dp, and button height grows with the system font size.
   With the system "remove animations" setting on, end-of-run and result animations are skipped.
   Not handled yet: white text on the orange bin has low contrast (about 2:1), and there is no color-blind mode.
9. **End-of-run transitions**: when a run ends, the play screen dims and shows a "Level cleared!" or "Level failed" banner while the items fly away, then the result screen slides up and reveals the stars, score and buttons one by one. Scores are saved the moment the run ends; only the screen switch waits for the animation.
10. **Item unlocks and the item guide**: the unlock schedule lives in `ItemUnlocks` (`game/Levels.kt`), so each level's item pool and the player's unlocked items come from the same rule. The start screen keeps only the two modes up front; How to play and the leaderboards open in dialogs, and the item guide is its own screen.

## Project structure

```
app/src/main/java/com/example/campussupply/
├── MainActivity.kt        Entry point; switches screens by state (with transitions) and applies the language setting
├── GameViewModel.kt       Screen state and game progress (advanced by `tick(dt)`); storage and sound are injected through the constructor (production wiring in factory)
├── game/
│   ├── Models.kt          Category / ItemType / Difficulty / LevelTheme / BeltItem / GameState
│   ├── Levels.kt          Campaign: 12 LevelDefs, four Goal types, star progress (CampaignProgress)
│   └── GameEngine.kt      All game rules (Endless and Campaign; pure Kotlin with no Android dependency, unit-testable)
├── data/
│   ├── Analytics.kt       Player event output (Firebase Analytics when configured, otherwise Logcat only; see docs/ANALYTICS.md)
│   ├── CloudServices.kt   Firebase entry point (anonymous sign-in, Crashlytics); all disabled without google-services.json
│   ├── GlobalLeaderboard.kt   Firestore global leaderboard for Endless
│   ├── Stores.kt          ScoreStore / SettingsStore / CampaignStore / SoundEffects interfaces (the ViewModel depends only on these)
│   ├── ScoreRepository.kt Top 5 scores per difficulty
│   ├── CampaignRepository.kt Best stars per campaign level
│   ├── SettingsRepository.kt  Reads and writes GameSettings (sound, vibration, difficulty, language…)
│   ├── SoundPlayer.kt     Sound effects (SoundPool, files in res/raw)
│   └── MusicPlayer.kt     Looping background music (MediaPlayer)
└── ui/
    ├── Theme.kt           Colors and shared sizes (Dimens)
    ├── StartScreen.kt, GameOverScreen.kt, SettingsScreen.kt
    ├── LevelSelectScreen.kt, LevelResultScreen.kt   Level select and level result (stars on a clear / retry on a fail)
    ├── Reveal.kt, Motion.kt   Step-by-step reveal on result screens; reading the system "remove animations" setting
    ├── GameLoop.kt        Drives the game from the Compose frame clock (withFrameNanos); stops completely when paused or in the background
    ├── Localized.kt       Switches the whole UI to the chosen language's resources immediately
    ├── PixelUi.kt         Pixel components: nine-patch backgrounds, buttons, panels, switches, icons (nearest-neighbor scaling)
    ├── Icons.kt           Maps items / destinations / skills to icons and text resources
    └── play/              The play screen, split by area
        ├── PlayScreen.kt  Lays out the areas and coordinates sort feedback (positions, flights, screen shake)
        ├── Hud.kt, GoalBar.kt, Belt.kt, SkillBar.kt, BinRow.kt, PauseOverlay.kt, LevelIntro.kt
        ├── EndOverlay.kt  The end-of-run banner and falling stars
        └── SortFx.kt      Sort feedback animations (fly into the bin, bounce back, shake, floating points)
app/src/main/res/drawable-nodpi/px_*.png   60 pixel sprites at 16x16 (items, destinations, skills, small UI icons)
app/src/main/res/drawable-nodpi/ui_*.png   14 Kenney nine-patches (buttons and panels)
docs/art/                  Python scripts that generate the sprites, plus the originals and previews; art guidelines in docs/ART_STYLE.md
docs/store/                Google Play listing text, screenshots, icon and feature graphic
app/src/main/res/values/strings.xml, values-en/strings.xml   All UI text (Chinese / English)
app/proguard-rules.pro               R8 rules for the release build (no extra rules needed so far)
gradle/libs.versions.toml            Dependency and plugin versions in one place (version catalog)
app/src/test/                        112 unit tests: GameEngineTest (rules), LevelEngineTest (campaign: goals, stars, redirect, bin swap, unlocks, every level clearable with 3 stars), GameViewModelTest (tick, leaderboards, settings, end-of-run flow),
                                     GlobalLeaderboardViewModelTest / FirestoreLeaderboardTest, ScoreRepositoryTest / SettingsRepositoryTest, StringResourcesTest (Chinese and English strings match);
                                     Fakes.kt holds fake storage and sound
.github/workflows/ci.yml             Runs unit tests, lint, and debug and release builds on every push / PR
```

Design principle: **rules (GameEngine) are separate from the screen (Compose)**. On every frame (`GameLoop`) the ViewModel calls `engine.update(dt)`
and pushes an immutable `GameState` snapshot to a `StateFlow`; Compose only draws from that state. The belt is drawn with `Canvas`, and items are Kenney nine-patch cards
with a pixel sprite on top (`Icons.kt` does the mapping, so the `game/` package has no Android dependency).
Item colors are deliberately not tied to destination colors, so players can't clear levels by matching colors alone.

## Build and run

You need Android Studio (Narwhal or newer), or **JDK 17–21** with Android SDK 36.
(The project's Gradle 8.14 doesn't support JDK 25 yet; if your default JDK is newer, point `JAVA_HOME` at JDK 17 or 21.)

Cloud features (Firebase Analytics, Crashlytics, the global leaderboard) need your own Firebase project's `google-services.json` in `app/`.
Without it the app still builds and plays offline, and cloud features turn themselves off. See [docs/ANALYTICS.md](docs/ANALYTICS.md) for setup.

```bash
./gradlew testDebugUnitTest   # unit tests
./gradlew lintDebug           # Android lint; report at app/build/reports/lint-results-debug.html
./gradlew assembleDebug       # builds app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease     # R8-shrunk release build (unsigned unless signing is configured)
```

Or open the project folder in Android Studio and press Run. minSdk 24. On the first build Android Studio creates `local.properties` (the SDK path, ignored by git).

About the release build: `allowBackup` is off (leaderboards and settings aren't backed up to the cloud or moved to a new phone).
The `applicationId` is `io.github.mace6728.campusrush` (it can't change after publishing; the internal Kotlin package is still `com.example.campussupply`, which players never see).

## CI / CD

GitHub Actions (`.github/workflows/`):

- **CI** (`ci.yml`): every push to `main` and every pull request runs the unit tests and `assembleDebug` (the debug APK is downloadable from that run's Artifacts), plus Android lint in a separate job.
- **Release** (`release.yml`): pushing a `v*` tag builds an APK and the AAB for Google Play, and creates a GitHub Release:
  ```bash
  git tag v1.0.1 && git push origin v1.0.1
  ```
  With the `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD` secrets set, the release is signed; without them it falls back to a debug APK.
  Set `GOOGLE_SERVICES_JSON_BASE64` (the base64 of `app/google-services.json`) as well for the release to include Firebase.
  To create an upload key and encode it: `keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000`, then `base64 -w0 upload.jks`. **Never commit the keystore to the repo.**
- **Dependabot** (`dependabot.yml`): checks GitHub Actions and Gradle dependencies weekly, grouping each into one PR.
  AndroidX versions that need AGP 9 / compileSdk 37 (and Gradle 9) are excluded until the AGP 9 migration.

Before a release, bump `versionCode` / `versionName` in `app/build.gradle.kts`.
The full Google Play process is in [docs/RELEASE.md](docs/RELEASE.md). The privacy policy is public at <https://mace6728.github.io/Android-Game/privacy/> (source: [docs/privacy/index.html](docs/privacy/index.html)).

## Assets and licenses

- Items, destinations, skills and small icons (`res/drawable-nodpi/px_*.png`): **drawn for this project** as 16x16 pixel art,
  generated by `docs/art/gen_items.py` and `docs/art/gen_icons.py` (rectangles, ellipses, lines and automatic outlines), with no outside assets.
- Buttons and panels (`res/drawable-nodpi/ui_*.png`): [Kenney Pixel UI Pack](https://kenney.nl/assets/pixel-ui-pack) (Kenney Vleugels, www.kenney.nl),
  licensed [CC0](https://creativecommons.org/publicdomain/zero/1.0/) (public domain, commercial use allowed, attribution optional but given here).
  Only the nine-patch buttons and panels are used, drawn with nearest-neighbor scaling in `PixelUi.kt`; the belt and animations are drawn in Compose.
- Font: the system default (not a pixel font yet).
- Music and sound effects (`res/raw/*.ogg`): **synthesized for this project** by `docs/audio/gen_audio.py`, with no outside samples; see [docs/AUDIO_CREDITS.md](docs/AUDIO_CREDITS.md).
- Only the original's sorting gameplay is borrowed; the name, theme and text are original.

## AI usage report

See [docs/AI_USAGE_REPORT.md](docs/AI_USAGE_REPORT.md) (in Chinese).
