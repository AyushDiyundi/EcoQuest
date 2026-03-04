# 🌱 EcoQuest

> **Save the Planet. Level Up Your Life.**

EcoQuest is a Java desktop game that rewards real-world eco-friendly behaviour with XP, levels, and world-healing progression. Log how you travel, what you eat, and what you recycle — and watch a dying planet come back to life.

---

## 📸 Screens

| Menu | World | Profiles |
|------|-------|----------|
| Player stats, tips, achievement medals | Heal worlds, log quests, track CO₂ | Create, rename, delete profiles |

---

## 🚀 How to Run

**Requirements:** Java 21, Maven 3.x

```bash
mvn javafx:run
```

Or in IntelliJ: right-click `Launcher.java` → **Run 'Launcher.main()'**

> **Note:** Always run `Launcher`, not `Main`. See [Why Launcher?](#-why-launcher) below.

---

## 🗂️ Project Structure

```
src/
├── main/
│   ├── java/ecoquest/
│   │   ├── Launcher.java               ← entry point (run this)
│   │   ├── Main.java                   ← JavaFX Application class
│   │   ├── GlobalState.java            ← holds the active profile name
│   │   ├── model/
│   │   │   └── User.java               ← player data (name, XP, level)
│   │   ├── screens/
│   │   │   ├── MenuScreen.java         ← main hub screen
│   │   │   ├── WorldScreen.java        ← world healing + quest logging
│   │   │   ├── ProfilesScreen.java     ← create / rename / delete profiles
│   │   │   └── ScreenUtils.java        ← shared helpers (loadImage, showAlert, ROMAN[])
│   │   ├── service/
│   │   │   ├── GameEngine.java         ← XP calculation & level-up rules
│   │   │   ├── CarbonInterfaceService.java ← REST API (transport CO₂)
│   │   │   ├── FoodCarbonService.java  ← food emission factors & enum
│   │   │   ├── RecyclingCarbonService.java ← recycling factors & enum
│   │   │   ├── StreakService.java       ← daily streak tracking
│   │   │   ├── ProfileService.java     ← profile CRUD (validation layer)
│   │   │   ├── FactService.java        ← random eco tips
│   │   │   └── SoundService.java       ← background music & sound effects
│   │   └── database/
│   │       └── DatabaseHandler.java    ← all SQLite read/write
│   └── resources/ecoquest/
│       ├── img/                        ← world phase images (WorldXPY.png), logo, medals
│       └── sounds/                     ← Background.mp3, Quest.mp3, HealWorld.wav, etc.
└── test/java/ecoquest/
    ├── model/UserTest.java
    └── service/GameEngineTest.java
```

---

## 🎮 Features

### 👤 Player Profiles
- Create, rename, and delete profiles
- Each profile has independent XP, level, streak, CO₂ total, and world progress
- Switch profiles from the menu at any time via a dropdown dialog
- All data persists across sessions in SQLite

### 🌍 Five Worlds to Heal
- **5 worlds** — World I through World V (shown in Roman numerals)
- Each world has **6 visual phases** that change at every 20% health milestone:
  - 0% → dead wasteland
  - 1–20% → barren
  - 21–40% → dry and cracked
  - 41–60% → sprouts emerging
  - 61–80% → forests growing
  - 81–100% → lush and vibrant
- World health starts at **0%** and is healed using **Usable XP**
- **Heal World** — costs XP, adds exactly **+5% health**
- **Restore Nature** — cheaper option, adds a random **+1 to +4% health**
- Healing costs scale up as the world gets healthier:
  - Formula: `base = 20 + (health / 20) × 10`, multiplied by the world factor
  - At 0%: costs 20 XP. At 80%: costs 60 XP (World I)
- Each higher world costs more per heal:
  - World I ×1.0 · World II ×1.5 · World III ×2.0 · World IV ×2.5 · World V ×3.0
- A world must reach **100%** before the next can be unlocked
- **Unlock costs:** World II = 500 XP · III = 1000 · IV = 2000 · V = 4000
- Completing a world earns an **achievement medal** 🏆

### ⚔️ Quest Logging — 3 Categories
Log real eco-friendly actions to earn XP:

#### 🚗 Transport — Live REST API
Uses the **CarbonInterface API** (real HTTP POST) to calculate the car CO₂ for the same journey, then credits the difference as saved.

| Mode | CO₂/km | Savings vs car |
|------|--------|----------------|
| Bike | 0 kg/km | Full car emission saved |
| Walk | 0 kg/km | Full car emission saved |
| Bus  | 0.05 kg/km | ~74% of car emission |
| EV   | 0.05 kg/km | ~74% of car emission |

**Formula:** `CO₂ Saved = API car emission − (mode factor × km)`
**XP:** `(int)(CO₂ Saved × 100)`

If the API is unavailable, falls back to `0.19 kg/km` automatically.

#### 🥗 Food — Local Emission Factors
Calculates CO₂ saved by choosing a lower-carbon meal over the beef baseline.

| Choice | CO₂/meal | Saved vs Beef |
|--------|----------|---------------|
| Beef *(baseline)* | 1.50 kg | — |
| Chicken | 0.40 kg | 1.10 kg |
| Fish | 0.30 kg | 1.20 kg |
| Vegetarian | 0.15 kg | 1.35 kg |

**Formula:** `CO₂ Saved = (1.50 − meal_factor) × number_of_meals`
**XP:** `(int)(CO₂ Saved × 80)`

#### ♻️ Recycling — Local Emission Factors
Calculates CO₂ saved by recycling instead of sending to landfill.

| Material | CO₂ saved per kg recycled |
|----------|--------------------------|
| Metal    | 2.5 kg |
| Plastic  | 1.5 kg |
| Paper    | 0.9 kg |
| Glass    | 0.3 kg |

**Formula:** `CO₂ Saved = multiplier × weight_in_kg`
**XP:** `(int)(CO₂ Saved × 60)`

### ⭐ XP & Levelling
- **Total XP** — cumulative, never decreases
- **Usable XP** — separate pool spent on healing and unlocking worlds
- **Level threshold:** `level × 1000 XP` (Level 2 at 1000, Level 3 at 2000, …)
- Level-up uses a `while` loop — one big quest can jump multiple levels at once
- XP progress bar shows precise progress within the current level

### 🔥 Daily Streak
- Logs the date of each quest
- Consecutive daily activity increases the streak counter
- Skipping a day resets it to 1

| Streak | Icon | Days |
|--------|------|------|
| SPARK | 🔥 | 1–3 days |
| FLAME | 🔥🔥 | 4–10 days |
| BLUEFIRE | 🔥🔥🔥 | 11+ days |

- Persists across app restarts via SQLite

### 🏆 Achievement Medals
- One medal per world, displayed in the menu header
- **Locked medals** appear greyscale with a 🔒 icon
- **Unlocked medals** glow gold (JavaFX `DropShadow` effect)
- Click any medal to open the full achievements popup

### 💡 Tip of the Day
- A random eco fact on the menu screen
- Click 🔄 to load a new tip from `FactService`

### 🔊 Sounds

| Event | File |
|-------|------|
| Menu / World screens open | `Background.mp3` — looping ambient |
| Pop-up / notification | `ButtonClick.mp3` — soft click |
| Quest logged | `Quest.mp3` — upbeat fanfare |
| Level up | `Achievements.wav` — achievement sting |
| Heal World / Restore Nature | `HealWorld.wav` — healing chime |
| World reaches 100% | `WorldComplete.wav` — triumphant jingle |
| 🔇 mute button | Toggles all audio on/off |

---

## 🌐 REST API — CarbonInterface

EcoQuest uses the [CarbonInterface API](https://www.carboninterface.com) for real-time transport CO₂ data.

**Endpoint:** `POST https://www.carboninterface.com/api/v1/estimates`

**Request (JSON):**
```json
{
  "type": "vehicle",
  "distance_unit": "km",
  "distance_value": 10.0,
  "vehicle_model_id": "7268a9b7-17e8-4c8d-acca-57059252afe9"
}
```

**Response (JSON):**
```json
{
  "data": {
    "attributes": {
      "carbon_kg": 2.14
    }
  }
}
```

Parsed using **Gson** (`JsonParser.parseString()`).
The API call runs on a **JavaFX background `Task`** so the UI never freezes while waiting.

**API key:** Free plan — 200 requests/month. Sign up at [carboninterface.com](https://www.carboninterface.com/users/sign_up).

---

## 🗄️ Database — SQLite

All progress saves automatically to `ecoquest.db` in the project root.

| Table | What it stores |
|-------|----------------|
| `users` | username, total_xp, level, streak_count, streak_last_date, usable_xp, current_world, world_states (5 health values), unlocked_worlds (5 flags) |
| `activities` | username, type (Transport/Food/Recycling), details, co2_saved, timestamp |

Tables are created on first launch via `CREATE TABLE IF NOT EXISTS`.
Older database files are upgraded automatically via `migrate()` using `ALTER TABLE` — so existing saves are never wiped.

---

## 🧪 Tests

```bash
mvn test
```

| Test class | What it covers |
|-----------|----------------|
| `UserTest` | Constructor values, `addXp` accumulation, negative XP guard, `setLevel`, `setUsername`, `resetXp`, `toString` |
| `GameEngineTest` | `calculateXp` (normal / zero / negative), `checkLevelUp` (boundary + multi-level), `getProgressToNextLevel` (0% and 50%), `getXpForLevel` |

---

## 🔧 Tech Stack

| Technology | Purpose |
|-----------|---------|
| Java 21 | Language |
| JavaFX 21 | Desktop UI — pure Java, no FXML |
| SQLite + `sqlite-jdbc 3.44` | Persistent local database |
| Gson 2.10.1 | JSON parsing for REST API responses |
| `java.net.http.HttpClient` | HTTP POST to CarbonInterface |
| Maven | Build, dependency management, `mvn javafx:run` |
| JUnit 4.13.2 | Unit tests |

---

## ❓ Why Launcher?

`Main.java` extends `javafx.application.Application`. Running it directly in IntelliJ causes:

```
Error: JavaFX runtime components are missing
```

because the JVM checks for the JavaFX module **before** entering `main()`.

**Fix:** `Launcher.java` is a plain class with no JavaFX inheritance. The JVM starts fine, then calls `Main.main(args)`, which launches JavaFX correctly via the classpath.

```
Run Launcher → JVM starts normally → calls Main.main() → JavaFX launches  ✅
Run Main     → JVM checks modules  → "components missing"                  ❌
```

---

## 📦 Dependencies (`pom.xml`)

```xml
javafx-controls  21.0.2   <!-- UI components (Button, Label, ComboBox, etc.) -->
javafx-graphics  21.0.2   <!-- rendering engine -->
javafx-media     21.0.2   <!-- MediaPlayer for audio -->
gson             2.10.1   <!-- JSON parsing -->
sqlite-jdbc      3.44.0.0 <!-- SQLite database driver -->
junit            4.13.2   <!-- unit testing (test scope) -->
```

---

*EcoQuest — DHBW Java Project, 2026*
