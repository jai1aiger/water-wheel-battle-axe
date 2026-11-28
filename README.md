# Water Wheel Battle Axe (Fabric 26.2)

[![Minecraft](https://img.shields.io/badge/Minecraft-26.2-3B8526?style=flat-square)](https://www.minecraft.net/)
[![Loader](https://img.shields.io/badge/Fabric-0.20.1+-DBD0B4?style=flat-square)](https://fabricmc.net/)
[![Java](https://img.shields.io/badge/Java-25-ED8B00?style=flat-square)](https://adoptium.net/)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg?style=flat-square)](./LICENSE)

A **Blue Berserker Greataxe** mod featuring a 10-second rotating **Water Wheel defensive shield**, a **Ground-Chop Shockwave Slam**, and a **Thrown Vertical Water Wheel** projectile that detonates a hydro-slash shockwave and returns along a curved parabolic boomerang path.

> **Interactive Live 3D Studio (Safe Browser Sandbox):**
> - **Live Web App:** https://jai1aiger.github.io/water-wheel-battle-axe/
> - This repository includes a Three.js **Live Code & 3D Parameters Studio** (`live-preview/`, deployed to GitHub Pages and Vercel-ready via `vercel.json`). Any edits made in the public web studio run inside your browser sandbox (`SANDBOX LIVE`) and **never modify the original mod or compiled `.jar`**.

---

## Requirements

- **Minecraft:** `26.2`
- **Mod Loader:** `Fabric Loader >= 0.20.1`
- **Dependencies:** `Fabric API` (`0.161.0+26.2`)
- **Java:** `25+`

---

## How to Use the Mod

### 1. Item & Innate Enchantments
- **Item ID:** `water_wheel_axe:water_wheel_axe` (unbreakable, fire-resistant, Epic rarity).
- Comes pre-infused with **Sharpness V**, **Smite V**, **Bane of Arthropods V**, **Efficiency V**, **Fortune III**, **Silk Touch I**, **Unbreaking III**, and **Mending I**.

### 2. Crafting Recipes (3x3 Crafting Table)
Craft with **1 Netherite Axe** in the center surrounded by **4 Beacons** and **4 Hearts of the Sea** in either alternating pattern:

- **Pattern A (`water_wheel_axe.json`):**
  ```text
  B H B
  H A H
  B H B
  ```
- **Pattern B (`water_wheel_axe_cross.json`):**
  ```text
  H B H
  B A B
  H B H
  ```
*(where `A` = Netherite Axe, `B` = Beacon, `H` = Heart of the Sea)*

### 3. Abilities & Controls

| Ability | Trigger | Effect |
| :--- | :--- | :--- |
| **1. Ground-Chop Shockwave** | **Double Right-Click** (`450 ms` window, `5s` cooldown) | Performs an overhead two-handed axe chop that fractures blocks (`3`-block radius), launches a `10`-block shockwave (`10.0` damage, `~15`-block knockback), and shakes nearby cameras (`32`-block radius). |
| **2. Water Wheel Shield & Charge** | **Hold Right-Click** (up to `10s` / `200` ticks) | Deploys a spinning `4.0`-block radius horizontal Water Wheel aura around the player that damages (`2.0` / tick-window) and repels nearby entities (`2.6`-block inner push radius) while filling the blue **Charge** boss bar. |
| **3. Thrown Vertical Water Wheel** | **Right-Click at 100% Charge** | Launches the spinning axe + water wheel end-over-end (`600.0` direct impact damage + `8.0`-block TNT-scaled hydro-slash blast without breaking blocks), then curves back to your original hand slot via a quadratic Bezier parabola. |

---

## Installation (Players & Modpacks)

1. Install **Fabric Loader `0.20.1+`** for **Minecraft `26.2`** and place **Fabric API** into your `.minecraft/mods/` folder.
2. Download `water_wheel_axe-1.0.0.jar` from [GitHub Releases](../../releases) and drop it into `.minecraft/mods/`.
3. Launch with **Java 25+**.

---

## Live 3D Studio & Parameter Preview (`live-preview/`)

### Hosted Live View (Direct Link + Vercel)
- **Live Deployed Studio (GitHub Pages):** https://jai1aiger.github.io/water-wheel-battle-axe/
- **Vercel One-Click Deploy:** Deploy directly to Vercel using [`vercel.json`](./vercel.json):

[![Deploy with Vercel](https://vercel.com/button)](https://vercel.com/new/clone?repository-url=https://github.com/jai1aiger/water-wheel-battle-axe)

- **Modes:** `1. Battle Axe (3D Model)`, `2. Thrown Water Wheel Axe`, `3. Water Wheel Ring (Animated)`, `4. Two-Handed Charge + Aura`, `5. Ground-Chop Shockwave Slam`.
- **Safe Editing:** Edits to Java constants, JSON models, or sliders on the hosted web view remain in browser memory (`SANDBOX LIVE`) with **Export** and **Reset** controls — original repository files and mod JARs stay completely untouched.

### Run Locally (2-Way Sync with VS Code)
```bash
cd live-preview
npm install
node server.js
```
Open `http://127.0.0.1:4174` — edits in VS Code (`src/main/java/...` or `src/main/resources/assets/...`) or in the studio UI update the 3D viewport via SSE in real time.

---

## Building the Mod from Source

```bash
gradle build
```
Compiled JARs are output to `build/libs/`.
