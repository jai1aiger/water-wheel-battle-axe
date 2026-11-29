# Water Wheel Battle Axe (Fabric 26.2)

[![Minecraft](https://img.shields.io/badge/Minecraft-26.2-3B8526?style=flat-square)](https://www.minecraft.net/)
[![Loader](https://img.shields.io/badge/Fabric-0.20.1+-DBD0B4?style=flat-square)](https://fabricmc.net/)
[![Java](https://img.shields.io/badge/Java-25-ED8B00?style=flat-square)](https://adoptium.net/)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg?style=flat-square)](./LICENSE)

A **Blue Berserker Greataxe** mod featuring a 10-second rotating **Water Wheel defensive shield**, a **Ground-Chop Shockwave Slam**, and a **Thrown Vertical Water Wheel** projectile that detonates a hydro-slash shockwave and returns along a curved parabolic boomerang path.

> **Interactive Live 3D Studio & In-Page Guide (Safe Browser Sandbox):**
> - **Live Web App:** https://jai1aiger.github.io/water-wheel-battle-axe/
> - Includes an in-page **How to Use & Abilities** guide panel alongside the Three.js **Live Code & 3D Parameters Studio** (`live-preview/`, deployed to GitHub Pages and Vercel-ready via `vercel.json`). Any edits made in the public web studio run strictly inside your browser sandbox (`SANDBOX LIVE`) and **never modify the original mod or compiled `.jar`**.

---

## Requirements

- **Minecraft:** `26.2`
- **Mod Loader:** `Fabric Loader >= 0.20.1`
- **Required Dependency:** `Fabric API` (`0.161.0+26.2`)
- **Java:** `25+`

---

## How to Install & Use the Modpack

### 1. Installing the Mod / Modpack
1. Install **Fabric Loader `0.20.1+`** for **Minecraft `26.2`** in your launcher (Official Minecraft Launcher, Prism Launcher, Modrinth App, or SKlauncher) and configure **Java `25+`**.
2. Download `water_wheel_axe-1.0.0.jar` from [GitHub Releases](../../releases) and place it along with **Fabric API (`0.161.0+26.2`)** into your instance's `.minecraft/mods/` (or `.minecraft/instances/<InstanceName>/mods/`) folder.
3. **Recommended 26.2 Fabric Modpack Stack (Optional Performance & QoL Mods):**
   - `sodium-fabric-0.9.2+mc26.2.jar` + `iris-fabric-1.11.4+mc26.2.jar`
   - `lithium-fabric-0.25.3+mc26.2.jar` + `ferritecore-9.0.0-fabric.jar` + `ImmediatelyFast-Fabric-1.16.5+26.2.jar` + `entityculling-fabric-1.11.3-mc26.2.jar`
   - `cloth-config-26.2.155.jar` + `modmenu-20.0.3.jar` + `Gamma-Utils-Fabric-3.1.3+mc26.2.jar`
4. **Combining with Companion 26.2 Mods:** You can run `water_wheel_axe-1.0.0.jar` alongside `shang_chi_ten_rings-1.0.0.jar` ([shang-chi-ten-rings](https://github.com/jai1aiger/shang-chi-ten-rings)) and `NetherSpearMod-1.0.0.jar` ([nether-spear-mod](https://github.com/jai1aiger/nether-spear-mod)) inside the same `26.2` `mods/` folder with zero conflicts.
5. **Multiplayer:** Install `water_wheel_axe-1.0.0.jar` + `Fabric API` on **both** the server and all clients so the spinning Water Wheel aura, Ground-Chop pose, parabolic axe projectile, and camera shake synchronize cleanly.

### 2. Getting the Axe In-Game
- **Item ID:** `water_wheel_axe:water_wheel_axe` (Epic rarity, **Fire Resistant**, **Unbreakable**, stack size `1`).
- **Creative Mode:** Grab it directly from the **Combat** creative tab.
- **Command:**
  ```mcfunction
  /give @s water_wheel_axe:water_wheel_axe
  ```
- **Innate Enchantments (Pre-Infused Automatically):**
  **Sharpness V**, **Smite V**, **Bane of Arthropods V**, **Efficiency V**, **Fortune III**, **Silk Touch I**, **Unbreaking III**, and **Mending I**.
- **Survival Crafting Recipes (3x3 Crafting Table):**
  Place **1 Netherite Axe** (`A`) in the center surrounded by **4 Beacons** (`B`) and **4 Hearts of the Sea** (`H`) in either alternating pattern:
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

---

## Abilities & Controls (Complete Guide)

All abilities work while holding the **Water Wheel Battle Axe** in either your **Main Hand** or **Offhand**:

### Quick Reference Table

| Ability | Exact Trigger | Duration / Cooldown | Key Effects & Stats |
| :--- | :--- | :--- | :--- |
| **1. Ground-Chop Shockwave** | **Double Right-Click** quickly (`450 ms` double-tap window; works aiming at air, blocks, or entities) | `16`-tick (`0.8s`) slam animation (impacts at tick `9`); **`5s` (`100` ticks) cooldown** | Two-handed overhead axe chop that temporarily fractures blocks (`3`-block radius, cracks clear after `35` ticks without destroying terrain), emits a `10.0`-block expanding dust shockwave dealing **`10.0` damage (`5 hearts`)**, blasts targets back (`~15`-block horizontal push + `0.74` upward lift), and shakes cameras within `32` blocks. |
| **2. Water Wheel Shield & Charge** | **Hold Right-Click** continuously | Up to **`10s` (`200` ticks)** to reach `100%`; visual aura & blue **Charge** Boss Bar appear after `5` ticks (`0.25s`) | Deploys a spinning `4.0`-block radius horizontal Water Wheel aura around you. Deals **`2.0` damage (`1 heart`)** every `10` ticks to enemies within `4.0` blocks and violently repels entities inside `2.6` blocks (`1.95` horizontal push every `6` ticks). Releasing early cancels the charge cleanly (quick taps `<= 6` ticks also prime the Double Right-Click Slam). |
| **3. Thrown Vertical Water Wheel** | Hold Right-Click for `10s` until Boss Bar hits **100%** (Trident Return chime plays), then **Click Right-Click** | `45` ticks max outbound flight, followed by a `22–52` tick Bezier boomerang return | Launches the axe + vertical Water Wheel end-over-end (`2.15` velocity). On impact (entity, block, or max range), deals **`600.0` direct impact damage (`300 hearts`)** plus an **`8.0`-block TNT-scaled hydro-slash AoE blast** (zero block destruction, zero TNT sound), randomly flings all nearby targets outward, shakes cameras (`32` blocks), and curves back along a quadratic Bezier parabola into your exact original hand/slot. |
| **4. Berserker Melee & Utility** | **Left-Click** attack / mine | Standard Netherite Axe swing (`ToolMaterial.NETHERITE`, `5.0F` bonus, `-3.0F` speed) | Combines Sharpness V + Smite V + Bane of Arthropods V melee hits with Efficiency V + Fortune III + Silk Touch I harvesting and unbreakable fireproof durability. |

### Recommended Combat Flow
1. **Crowd Control Opener:** **Double Right-Click** (`450 ms` tap-tap) to slam the ground, crack the floor, and knock attackers ~15 blocks backward (`5s` cooldown).
2. **Defensive Zone & Charge:** **Hold Right-Click** to surround yourself with the `4.0`-block spinning Water Wheel barrier that pushes back melee rushers (`2.6`-block inner repel) while filling the blue **Charge** Boss Bar over `10s`.
3. **100% Hydro-Slash Nuke:** Once the Boss Bar locks at `100%`, release and **Right-Click** at your target to hurl the Vertical Water Wheel for `600.0` direct damage + `8.0`-block AoE hydro-slash blast, then catch it cleanly as it boomerangs back to your hand.

---

## Live 3D Studio & Parameter Preview (`live-preview/`)

### Hosted Live View (Direct Link + Vercel)
- **Live Deployed Studio (GitHub Pages):** https://jai1aiger.github.io/water-wheel-battle-axe/
- **Vercel One-Click Deploy:** Deploy directly to Vercel using [`vercel.json`](./vercel.json):

[![Deploy with Vercel](https://vercel.com/button)](https://vercel.com/new/clone?repository-url=https://github.com/jai1aiger/water-wheel-battle-axe)

- **In-Page Guide:** Click **How to Use & Abilities** in the studio HUD to view modpack setup, crafting recipes, and clickable ability previews directly in the browser.
- **3D Stage Modes:** `1. Battle Axe (3D Model)`, `2. Thrown Water Wheel Axe`, `3. Water Wheel Ring (Animated)`, `4. Two-Handed Charge + Aura`, `5. Ground-Chop Shockwave Slam`.
- **Safe Editing:** Edits to Java constants, JSON models, or sliders on the hosted web view stay in browser memory (`SANDBOX LIVE`) with **Export** and **Reset** controls — original repository files and mod JARs stay completely untouched.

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
