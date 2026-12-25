# 💎 Treasure Catcher — Native Java Android Game

[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B-3DDC84?logo=android&logoColor=white)](TreasureCatcher-RashidZada.apk)
[![Language](https://img.shields.io/badge/Language-Java%2017-ED8B00?logo=openjdk&logoColor=white)](TreasureCatcherAndroid/app/src/main/java/com/rashidzada/treasurecatcher)
[![APK](https://img.shields.io/badge/APK-Ready%20to%20Install-F59E0B)](TreasureCatcher-RashidZada.apk)

A vibrant, joyful, and super-responsive **2D arcade treasure-catching game** built from scratch in **pure native Java for Android** (plus the original HTML5 web prototype). Designed to feel alive, easy to pick up, and endlessly replayable for students of all ages — runs smoothly at **60 FPS**, works **100% offline**, and weighs under **100 KB**.

---

## 👨‍💻 Developer

- **Built by:** Software Eng. **Rashid Zada**
- **Contact / Phone:** `03470983567`
- **GitHub:** [@Rashidzada](https://github.com/Rashidzada)

---

## 📱 Download & Install APK (Ready for Clients)

The signed, ready-to-install Android APK is included directly in this repository:

👉 **[`TreasureCatcher-RashidZada.apk`](TreasureCatcher-RashidZada.apk)**

### How to Install on an Android Phone
1. Download [`TreasureCatcher-RashidZada.apk`](TreasureCatcher-RashidZada.apk) to your Android device.
2. Tap the downloaded APK file.
3. If prompted, allow **Install from Unknown Sources** for your browser or file manager.
4. Tap **Install** and launch **Treasure Catcher**!

> Compatible with **Android 7.0 (API 24)** up to **Android 15+ (API 35)** — zero internet required.

---

## ✨ Key Features

- **Dynamic Living World (4 Biomes):** As your level rises, the sky smoothly transforms from **Sunny Meadow** (rotating sunbeams, fluffy clouds, flying birds, swaying flowers) → **Golden Sunset** → **Starry Treasure Night** (crescent moon, twinkling stars, glowing fireflies) → **Magic Aurora**.
- **Expressive Animated Hero:** 60 FPS animated character who leans into runs, kicks up sneaker dust, blinks naturally, **looks upward at the nearest falling gem**, celebrates catches with happy jumps, and visibly stacks gems in his woven basket.
- **5 Unlockable Hero Outfits (100% Free via In-Game Coins):**
  - *Classic Explorer* (Default)
  - *Super Scholar* (Varsity green + glasses)
  - *Royal Prince* (Golden crown + flowing cape)
  - *Ninja Catcher* (Teal headband with fluttering ribbons)
  - *Golden Legend* (Ultimate champion outfit)
- **Combo Multiplier & FEVER Mode:** Catch consecutive treasures to build up to **x5 combos** and activate **FEVER MODE** at a 10-catch streak for **Double Points** and golden visuals!
- **Student Ranks & Infinite Missions:** Climb from *Rookie Catcher* → *Gem Hunter* → *Treasure Scout* → *Diamond Master* → *Royal Legend* → *Grand Champion*, while completing rotating missions for bonus coins.
- **3 Difficulty Modes:** **EASY** (forgiving basket & relaxed pace), **NORMAL** (classic arcade), and **PRO** (fast drops + 1.5× score!).
- **Effortless Dual Controls:** Slide your finger **anywhere on the screen** for instant movement, or use the optional **on-screen ◀ ▶ buttons**.
- **Built-In Procedural Java Audio & Haptics:** Real-time `AudioTrack` PCM synthesizer with rising pentatonic combo chimes, crown fanfares, bomb effects, toggleable background marimba melody, and gentle vibration feedback.
- **In-App Developer Card:** Features developer credits for **Software Eng. Rashid Zada** (`03470983567`) with one-tap Call and Copy Number actions.

---

## 💎 Treasures, Power-Ups & Hazards

| Item | Effect | Value / Duration |
| :--- | :--- | :--- |
| 🟢 **Emerald Orb** | Common treasure | `+30 pts` + Coins |
| 🪙 **Gold Coin** | 3D spinning gold coin | `+50 pts` + Coins |
| 🔴 **Ruby Gem** | Faceted ruby | `+75 pts` + Coins |
| 💎 **Sky Diamond** | Sparkling rare diamond | `+100 pts` + Coins |
| 👑 **Royal Crown** | Royal bonus treasure | `+150 pts` + Coins |
| 🧰 **Mega Treasure Chest** | Ultra-rare jackpot | `+250 pts` + Coins |
| 🧲 **Gem Magnet** | Pulls nearby gems into your basket | `7.0 seconds` |
| 🛡️ **Bubble Shield** | Safely blocks 1 bomb hit | Until triggered |
| ❤️ **Extra Life Heart** | Restores 1 heart (or `+150 pts` if full) | Instant |
| ⏱️ **Slow Time Clock** | Gently slows falling speed | `5.5 seconds` |
| 💣 **Danger Bomb** | Avoid! Explodes on catch | `-1 Life` & resets combo |

---

## 📂 Repository & Source Code Structure

```text
Treasure Catcher Game/
├── README.md                                  # Project documentation
├── TreasureCatcher-RashidZada.apk             # Signed, ready-to-install Android APK
├── Treasure Catcher Game.html                 # Original HTML5 Canvas web version
└── TreasureCatcherAndroid/                    # Complete native Java Android project
    ├── build.gradle
    ├── settings.gradle
    ├── gradle.properties
    ├── gradlew / gradlew.bat                  # Gradle wrapper scripts
    └── app/
        ├── build.gradle
        ├── proguard-rules.pro
        └── src/main/
            ├── AndroidManifest.xml
            ├── res/                           # Adaptive & PNG launcher icons, strings, themes
            └── java/com/rashidzada/treasurecatcher/
                ├── MainActivity.java          # Immersive fullscreen Activity & contact callbacks
                ├── GameView.java              # 60 FPS SurfaceView loop, physics, input & missions
                ├── WorldRenderer.java         # Dynamic sky biomes, hero character, items & FX
                ├── UiOverlayRenderer.java     # HUD, Home, Shop, Missions, Guide, Settings, Dev Card
                ├── SoundEngine.java           # Procedural Java AudioTrack PCM SFX & music loop
                ├── GameStorage.java           # SharedPreferences persistence (scores, coins, outfits)
                └── GameModels.java            # Core enums, outfits, items, ranks & data models
```

---

## 🛠️ Building from Source (Android Studio / Gradle)

### Requirements
- **JDK 17**
- **Android SDK** (Platform API 35 & Build-Tools 35.0.0)
- **Android Studio** (or command-line Gradle)

### Option 1: Android Studio
1. Clone this repository.
2. Open the `TreasureCatcherAndroid` folder in **Android Studio**.
3. Wait for Gradle Sync to finish, then click **Run ▶** or **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

### Option 2: Command Line
```bash
cd TreasureCatcherAndroid
./gradlew assembleDebug
```
On Windows PowerShell:
```powershell
cd TreasureCatcherAndroid
.\gradlew.bat assembleDebug
```
The built APK will be generated in `TreasureCatcherAndroid/app/build/outputs/apk/debug/`.

> **Release Signing Note:** For security, the private release keystore (`treasurecatcher-release.jks`) is excluded from Git via `.gitignore`. To build your own signed release APK, place a keystore at `TreasureCatcherAndroid/app/treasurecatcher-release.jks` (or update `signingConfigs.release` in `app/build.gradle`) and run `.\gradlew.bat assembleRelease`.

---

## 🌐 Original Web Prototype

You can also open [`Treasure Catcher Game.html`](Treasure%20Catcher%20Game.html) directly in any desktop or mobile web browser to see the original HTML5 version before the native Java Android redesign.

---

## 📄 License & Credits

Developed with care by **Software Eng. Rashid Zada** — Contact: **03470983567**.
