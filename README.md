# Star Signs (Fabric, Minecraft Java 26.2)

An SMP-themed mod. Every player is bound to one of **12 star signs**. Each sign has:

- one **active ability** you trigger with a keybind (default **R**), with its own cooldown and particle/sound effects
- **3 passives** that are always on
- the **Astral Orb** item, which rerolls your sign into a different one

You are assigned a random sign the first time you join a world/server. Signs are saved per player (UUID) in the world folder (`starsigns.properties`).

## Requirements

| Thing | Version |
|---|---|
| Minecraft Java Edition | 26.2 |
| Fabric Loader | 0.19.3 or newer |
| Fabric API | 0.161.1+26.2 (or newer 26.2 build) |
| Java | 25 (the launcher bundles it for 26.x) |

## Install in a launcher

1. Create a **Fabric 26.2** profile/instance (Prism, MultiMC, ATLauncher, Modrinth App, CurseForge, or the vanilla launcher with the Fabric installer).
2. Put **Fabric API** and **`starsigns-1.0.0.jar`** into the instance's `mods` folder.
3. Launch. Servers: put both jars in the server's `mods` folder (clients that join also need the mod, because of the keybind).

## Build the jar

You need **JDK 25** installed (e.g. Temurin 25).

```
./gradlew build          # Linux / macOS
gradlew.bat build        # Windows
```

The finished jar is `build/libs/starsigns-1.0.0.jar` (ignore the `-sources` jar).

No JDK? Push this folder to a GitHub repo: the included workflow (`.github/workflows/build.yml`) builds it on every push and uploads the jar as a downloadable artifact.

## The 12 signs

| Sign | Ability (cooldown) | Passives |
|---|---|---|
| Aries | **Ram's Charge** (22s): fiery dash that rams enemies | Fire immunity, Haste I, Strength I below 5 hearts |
| Taurus | **Titan's Stomp** (28s): shockwave, launch + slow | +2 hearts, Resistance I while sneaking, immune to Hunger/Nausea |
| Gemini | **Mirror Blink** (20s): blink forward, twin afterimage detonates | Speed I, Jump Boost I, no fall damage |
| Cancer | **Tidal Shell** (30s): 6s shell, reflects damage | Water Breathing, Dolphin's Grace in water, Resistance I below 50% HP |
| Leo | **Solar Roar** (35s): blast, ignite, self Strength II | Strength I + Regen I in daylight, ignites attackers, Resistance I at full HP |
| Virgo | **Blooming Grace** (30s): heal self + allies, cleanse, grow crops | Luck I, immune to Poison/Hunger/Nausea, slow hunger refill |
| Libra | **Scales of Judgement** (30s): damage scales with your missing HP, heals you | Slow Falling while sneaking in air, Speed I below 50% HP, immune to Weakness |
| Scorpio | **Venom Strike** (26s): poison/wither beam + toxic cloud, you turn invisible | Night Vision, immune to Poison/Wither, Strength I in the dark |
| Sagittarius | **Starfall Volley** (24s): 7 piercing starlight beams | Jump Boost II, Speed I sprinting, 25% projectile dodge |
| Capricorn | **Summit Leap** (30s): leap sky-high, shockwave on landing | No fall damage, Jump Boost I, immune to Slowness/Mining Fatigue, Resistance I above Y=100 |
| Aquarius | **Cascade** (24s): water cone, knockback, extinguish | Regen I + Speed I in water/rain, lightning immunity, can't burn while wet |
| Pisces | **Dreamtide** (32s): whirlpool pulls enemies, then nausea burst, you fade | Dolphin's Grace in water, Night Vision underwater, 15% dodge of any attack |

## Astral Orb (reroll item)

- Recipe: 4 Amethyst Shards (corners), 4 Glowstone Dust (edges), 1 Eye of Ender (centre). Also in the Tools & Utilities creative tab.
- Right-click: consumes one orb, picks a **different** random sign, plays a star-spiral effect, and starts a 20s ability cooldown.

## Commands

- `/starsign`: show your sign, ability and passives
- `/starsign list`: list all signs
- `/starsign set <player> <sign>`: moderator+, force a sign

## Changing the keybind

Options > Controls > Key Binds > **Star Signs**.

## Tuning

Cooldowns, colours and descriptions are in `StarSign.java`; damage numbers and ranges are in `Abilities.java`; passives are in `Passives.java`.
