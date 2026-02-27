# AVERTROX-CASES

<p align="center">
  <b>Advanced Loot Box and Case Opening Framework for Spigot/Paper 1.20.4</b><br>
  Developed by <b>TrulyKing03</b>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/version-1.0.0-brightgreen.svg?style=for-the-badge" alt="Version"/>
  <img src="https://img.shields.io/badge/API-Spigot%201.20.4-blue?style=for-the-badge" alt="Spigot API"/>
  <img src="https://img.shields.io/badge/Language-Java%2017-orange?style=for-the-badge" alt="Java 17"/>
  <img src="https://img.shields.io/badge/Storage-YAML-informational?style=for-the-badge" alt="Storage"/>
  <img src="https://img.shields.io/badge/Status-Active-success?style=for-the-badge" alt="Status"/>
  <img src="https://img.shields.io/badge/License-Private-red?style=for-the-badge" alt="License"/>
</p>

---

## Overview

**AvertoxCases** is a complete loot box + opening animation infrastructure designed for RPG and progression servers.

It includes:
- Three configurable case tiers (Basic, Rare, Legendary)
- Buy flow with Vault economy integration and per-box cost control
- Per-player case inventory persistence in YAML
- Weighted rarity pipeline (`COMMON`, `RARE`, `EPIC`, `LEGENDARY`)
- Per-item drop weights inside each rarity pool
- CS:GO-style reel animation with gradual slowdown and final reveal
- Configurable start/spin/reveal sounds and opening background music
- Firework celebration at reveal location
- Global chat broadcasts for opening start and winning reward

---

## Feature Matrix

| System | Included |
|---|---|
| Core Managers | `LootBoxService`, `CaseDataStore`, `CaseOpeningManager` |
| Box Types | Basic, Rare, Legendary (config-defined) |
| Drop Pipeline | Rarity weight roll + per-item weighted roll |
| Persistence | Player case counts in YAML (`data.yml`) |
| Storage Backends | YAML |
| Integrations | Vault economy runtime hook (optional at runtime) |
| GUI | Case Shop GUI + Reel Opening Inventory |
| Feedback UX | Broadcasts, spin audio, reveal sound, firework effect |
| Safety Guards | One active opening per player, close-prevention during spin, quit/kick refund |
| Admin Commands | `/cases give`, `/cases reload` |
| Extensibility | Add new box types/rewards/effects directly in config |

---

## Requirements

- Java 17
- Maven 3.8+
- Spigot/Paper 1.20.4-compatible server
- Optional: Vault + economy provider (required for `/cases buy` and shop purchases)

---

## Build

```bash
mvn clean package
```

Output jar:
- `target/avertox-cases-1.0.0.jar`

---

## Installation

1. Build and place jar in `plugins/`.
2. Start server once to generate config and data files.
3. Edit `plugins/AvertoxCases/config.yml`.
4. Adjust box/reward definitions under `boxes:` in config.
5. Restart server or run `/cases reload`.

---

## Configuration

Primary files:
- `src/main/resources/config.yml`
- `plugins/AvertoxCases/config.yml`
- `plugins/AvertoxCases/data.yml`

Key options:
- Message format and broadcast text (`messages.*`)
- Animation pacing (`animation.*`)
- Sound profile (start/spin/reveal/music under `sounds.*`)
- Firework behavior (`effects.firework.*`)
- Box catalog (`boxes.*`) with:
  - Display/icon/cost
  - Rarity chances
  - Reward list, item amount, lore, command rewards

Definition formats supported:
- YAML (`.yml`, `.yaml`)

Validation is applied at load; invalid or empty box data is skipped safely.

---

## Commands

### Player
- `/cases shop`
- `/cases boxes`
- `/cases buy <box> [amount]`
- `/cases open <box>`

### Admin (`cases.admin`)
- `/cases give <player> <box> [amount]`
- `/cases reload`

---

## Opening Effects

Supported opening effects:
- Chest opening start sound
- Spin click sound while items scroll
- Reveal sound on winner stop
- Repeating background music during animation
- Firework burst at player location

Opening lifecycle:
1. Player starts opening via command
2. Public chat broadcast announces opening start
3. Reel inventory scrolls weighted preview items
4. Spin slows down near end and lands on winning slot
5. Reward is granted (item + optional console commands)
6. Public chat broadcast shows winner item and rarity
7. Firework launches and inventory closes after reveal delay

---

## Data Design

### YAML storage files
- `data.yml`

Stored data:
- `players.<uuid>.boxes.<box_id>: <count>`

Persistence behavior:
- Updates save immediately after buy/give/open state change
- Data reloads on plugin startup

---

## API and Extensibility

Config-driven extension path:
- Add unlimited new box types under `boxes:`
- Add custom rewards with independent weights and rarity
- Attach console reward commands using `%player%`, `%item%`, `%rarity%`, `%box%`, `%amount%`
- Tune animation speed curve and reveal delay
- Replace sound profile with any valid Spigot sound enum
- Adjust broadcast templates for server branding

Code-level extension points:
- `LootBoxService` for custom roll logic
- `CaseOpeningSession` for animation behavior
- `ShopMenu` for purchase UX adjustments

---

## GUI Suite

Menus included:
- Loot Box Shop Menu (`/cases shop`)
- Case Opening Reel Inventory (auto-opens during `/cases open`)

Menu behavior:
- Shop items display box cost and owned count
- Click purchase directly from GUI
- Opening GUI is interaction-locked during animation
- Closing during opening is blocked until reveal completes

Reveal celebration:
- Firework burst at player location
- Level-up reveal cue (`ENTITY_PLAYER_LEVELUP` by default)

---

## Shop GUI Controls

Main shop (`/cases shop`):
- Click box icon: buy one case of that type
- Lore preview: shows price and owned quantity

Case management:
- `/cases boxes` to view owned counts by type
- `/cases buy <box> [amount]` for bulk purchases

---

## Understanding the Plugin (Player FAQ)

### What is a case?
A case is a purchasable loot box containing weighted random rewards.

### How do I get cases?
Use `/cases shop` for GUI purchases or `/cases buy <box> [amount]`.

### How do I open one?
Run `/cases open <box>` if you own at least one of that case type.

### What can I win?
Configured reward items and optional command rewards, grouped by rarity.

### Are drops random?
Yes. Rarity is rolled first (if configured), then a weighted reward from that rarity is selected.

### Can admins grant cases?
Yes. `/cases give <player> <box> [amount]`.

---

## How Systems Interact (Big Picture)

1. Box definitions load from config at startup/reload.
2. Players buy cases through command or shop GUI (Vault economy check).
3. Purchased cases are stored in player YAML data.
4. `/cases open` starts a locked opening session.
5. Reel animation runs with weighted preview sequence and slowdown.
6. Winning reward is granted and optional console commands execute.
7. Broadcast + sound + firework effects complete the reveal.
8. Session ends and player regains full inventory interaction.

---

## Progression Deep Dive

### 1) Case Lifecycle
Purchased/Granted -> Stored -> Opened -> Rolled -> Revealed -> Reward Granted.

### 2) Drop Logic
- Rarity chance map determines target rarity
- Matching rewards are filtered
- Reward chance map determines final item
- Fallback rolls from all rewards if rarity bucket is empty

### 3) Animation Curve
Reel advances in ticks with base delay, then progressively slows after `slow-start-step`.

### 4) Reward Delivery
Item rewards go to inventory (overflow drops naturally).
Command rewards run from console with placeholders.

### 5) Safety and Persistence
Opening is single-session per player and refunds on quit/kick before completion.
Case counts persist in YAML to survive restarts.

---

## Notes

- Built with Spigot API `1.20.4-R0.1-SNAPSHOT`
- Java 17 target
- Vault integration is runtime-discovered (no hard dependency required)

---

## Developer & Rights

Developed by **TrulyKing03**  
All rights reserved.  
Email: **TrulyKingDevs@gmail.com**

<p align="center">
  <sub><b>AvertoxCases</b> - Designed for engaging case-opening gameplay servers.</sub>
</p>
