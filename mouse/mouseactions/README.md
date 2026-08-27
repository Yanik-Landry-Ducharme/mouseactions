# Mouse Actions

A small, **client-side** Fabric mod for **Minecraft 1.21.11** that reproduces the
inventory-management behavior of Mouse Tweaks, with no dependency on that mod.
It only needs Fabric Loader + Fabric API, works on any server (it just simulates
the same clicks you'd make by hand), and stays out of the way in menus it doesn't
recognize.

## Features

| Gesture | What it does |
|---|---|
| **Right-drag with an item on the cursor** | Drops **one** item into each slot you pass over. Drag back over a slot to drop another. |
| **Left-drag with an item on the cursor** | **Gathers** every matching item in the window onto your cursor. |
| **Shift + left-drag with an item on the cursor** | **Quick-moves** every matching stack you pass over to the other inventory. |
| **Shift + left-drag with an empty cursor** | **Quick-moves** every stack you touch to the other inventory (sweep to dump a chest / your pack). |
| **Scroll wheel over a slot** | Moves items between the two inventories. Down = push items **out** of the hovered slot, up = pull matching items **in** — one per notch by default. |

Works in chests, barrels, shulker boxes, furnaces, hoppers, your survival
inventory, and anything else built on the standard container screen. The creative
inventory is intentionally left alone (its slots are special).

## Build it — the easy way (double-click)

1. Install **Java 21** once (normal installer, keep "Add to PATH" checked):
   https://adoptium.net/temurin/releases/?version=21&package=jdk
2. Double-click **`BUILD-MOD (double-click).bat`** (Windows) or
   **`BUILD-MOD (mac-linux).command`** (macOS/Linux).
3. Wait a few minutes (first run downloads Minecraft + Fabric). When it finishes,
   **`mouseactions-1.0.0.jar`** appears right next to the script and the folder pops open.

That's the whole build. If the script can't find Java it will tell you and open the
download page for you.

### Or, from a terminal

```bash
./gradlew build          # macOS / Linux
gradlew.bat build        # Windows
```

The finished mod is at `build/libs/mouseactions-1.0.0.jar` (ignore the
`-sources.jar`). The first build needs internet and takes a few minutes; later
builds are fast.

## Install it

1. Install **Fabric Loader** for 1.21.11 (https://fabricmc.net/use/installer/).
2. Put **Fabric API** for 1.21.11 in your `mods` folder
   (https://modrinth.com/mod/fabric-api).
3. Drop `mouseactions-1.0.0.jar` into the same `mods` folder.
4. Launch the Fabric 1.21.11 profile.

## Configure it

A config file is created on first launch at `.minecraft/config/mouseactions.json`.
Edit it and restart the game (or rejoin a world) to apply changes.

| Option | Default | Meaning |
|---|---|---|
| `enabled` | `true` | Master switch for everything. |
| `rmbTweak` | `true` | Right-drag refill. |
| `lmbTweakWithItem` | `true` | Left-drag gather / shift-drag matching quick-move. |
| `lmbTweakWithoutItem` | `true` | Shift + left-drag sweep quick-move. |
| `wheelTweak` | `true` | Scroll-wheel transfer. |
| `wheelScrollDirection` | `0` | `0` = down pushes out / up pulls in. `1` = inverted (flip this if scrolling feels backwards). |
| `wheelStackMode` | `false` | `false` = one item per notch. `true` = a whole stack per notch. |
| `wheelSearchOrder` | `0` | Which end of the other inventory to search first when moving items: `0` top-to-bottom, `1` bottom-to-top. |

## How it stays safe / lag-free

Every move is performed by calling the game's own `slotClicked` — exactly what
happens when you click a slot yourself — so the server sees ordinary clicks and
the client never desyncs. Nothing runs on a tick loop; it's all driven by your
actual mouse events, and per-drag guards make sure a slot isn't acted on twice.

## Renaming it

If you'd rather it be called something else, change `archives_base_name` /
`maven_group` in `gradle.properties`, the `id` / `name` in
`src/main/resources/fabric.mod.json`, and the `dev.guiduc.mouseactions` package.
