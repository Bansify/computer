# Bansify Computer — Real-Device TV Fixes, Charcoal `#212121` Visual Overhaul, Chrome Browser & Accessibility Shortcuts

This upgrade resolves every real Android TV / Set-Top Box issue observed on hardware while overhauling the entire desktop and app aesthetic into a unified neutral charcoal (`#212121`) dark theme with crisp white typography, Chrome-style browser UI, single-bar Web App windows, refined wider Windows 11 window controls, Accessibility-powered TV volume & global `F2`–`F12` app shortcuts, enlarged full-bleed TV icons, a wide taskbar search bar, and clear Android TV + Keyboard/Mouse README documentation.

---

## User Review & Critical Decisions

> [!IMPORTANT]
> All confirmed Phase 1 choices plus your visual & UI revision feedback are unified below. Click **Proceed** to begin implementation, or request any further edits.

- **Confirmed Decision 1 — All Installed Android Apps on Desktop**: Every installed Android & Android TV app appears automatically on the desktop alongside Bansify built-in apps and installed Web Apps, preserving drag-and-drop coordinates.
- **Confirmed Decision 2 — Global Custom App Shortcuts (`F2`–`F12`)**: Custom keyboard shortcuts configured in Settings work **globally from inside any app** via a dedicated Bansify Accessibility Service and also directly on the Bansify Desktop.
- **Confirmed Decision 3 — Wide Taskbar Search Bar**: A wide Windows 11 search bar (`240dp`–`280dp`) sits on the taskbar and opens Start Search immediately when clicked.
- **Revised Decision 4 — Neutral Charcoal `#212121` Dark System & Crisp White Text**: Replace all dark-blue surfaces (`#0A0F1A` / `#181D27` / `#283042`) and dark/black text-on-accent tokens (`onPrimary`) with a cohesive multi-shade `#212121` neutral charcoal hierarchy and pure white (`#FFFFFF`) text across the entire launcher and every built-in app.
- **Revised Decision 5 — Chrome-Style Browser & Single-Bar Floating Web Apps**: Redesign Bansify Browser to match Google Chrome's dark desktop UI, and eliminate the redundant second toolbar in floating Web App windows by integrating Back/Forward/Reload + a compact `⋮` options menu directly into the single top window titlebar.
- **Revised Decision 6 — Refined Floating Window Controls & Layered Shades**: Widen Minimize / Maximize / Close caption buttons to authentic Windows 11 proportions with clean hover states (transparent at rest, subtle `#3A3A3A` hover, vivid `#E81123` close hover) and clear active vs. inactive neutral shade layering.

---

## 1. Overview & Core Concept

- **What It Does**: Delivers a glare-free, TV-optimized Windows 11 desktop launcher in layered charcoal (`#212121`) with authentic Chrome browsing, clutter-free Web App windows, reliable Android TV volume & global function-key shortcuts, and zero wallpaper flicker.
- **Target Audience / Persona**: Users sideloading Bansify Computer onto an Android TV or Android Set-Top Box (configured as default Home launcher via Android Settings or ADB) using a physical USB/Bluetooth keyboard and mouse—not a TV remote.
- **Key Value**:
  - **Cohesive `#212121` Visual Polish**: Neutral charcoal elevation steps with pure white text eliminate muddy blue tints and unreadable black-on-dark labels across every screen.
  - **Blink-Free, TV-Legible Desktop**: Zero wallpaper flashing on mouse movement/clicks, all installed Android apps surfaced right on the desktop, larger full-bleed rounded-square taskbar/desktop icons, tighter grid spacing, and a wide taskbar search bar.
  - **Clutter-Free Windows & Chrome Familiarity**: Web App windows reclaim vertical space with a single unified titlebar, floating window controls look sharp and spacious, and Bansify Browser feels like desktop Google Chrome.
  - **True Hardware Integration**: Accessibility Service enables reliable TV volume control and system-wide `F2`–`F12` app shortcuts from inside any app.

---

## 2. User Experience & Visual Design

### Visual Identity & `#212121` Charcoal Shade Hierarchy
All apps, windows, menus, flyouts, dialogs, and overlays share a disciplined neutral charcoal shade ladder (zero dark-blue cast, zero black text on dark surfaces):

| Surface Role | Shade Token | Visual Purpose |
| :--- | :--- | :--- |
| Deepest Chrome / Canvas / Browser Tab Strip | `#171717` / `#1B1B1B` | Recessed strips, inactive tab wells, Omnibox interior, lock curtain |
| **Primary App & Window Background** | **`#212121`** | Main workspace surface across Settings, Explorer, Store, Browser New Tab, Notepad, Terminal, Task Manager |
| Active Titlebar / Sidebars / Taskbar / Cards | `#292929` | Subtle elevation above `#212121` for clear structural depth |
| Hover States / Inputs / Secondary Pills | `#323232` / `#3A3A3A` | Interactive controls, buttons, search bars, active tabs, hover feedback |
| Dividers & Window Borders | `#3E3E3E` (inactive) / `#525252` (active) | Crisp 1px edges with soft top highlight so overlapping dark windows never blur together |
| Primary Text & Text on Accent Buttons | **`#FFFFFF`** | High-contrast pure white text everywhere (`onSurface`, `onBackground`, `onPrimary`, `onPrimaryContainer`) |
| Secondary Captions & Metadata | `#B8B8B8` | Clean neutral silver for timestamps, subtitles, and hints |

### Key UI Upgrades & User Flows
1. **Blink-Free Desktop & All Installed Android Apps**:
   - The full-screen wallpaper canvas uses `indication = null` so mouse movement, hovering, and clicks never flash a ripple or scrim across the background.
   - All installed Android & Android TV apps automatically appear on the desktop grid alongside Bansify core apps and installed Web Apps, retaining drag-and-drop coordinates.
2. **TV-Sized Full-Bleed Icons & Wide Taskbar Search Bar**:
   - **Taskbar (`56dp` height, `#1E1E1E` / `#262626` subtle frosted charcoal)**:
     - App icons expand to **full-bleed `38dp` rounded-square tiles** (`10dp` corner radius) inside `46dp` slots—no more tiny glyph floating inside a cramped padded box.
     - **Wide Search Bar (`240dp`–`280dp` × `38dp`)**: Rounded `#303030` search pill next to Start (`Search apps, Android apps & web...` + subtle `Win / F1` badge) that opens Start Search immediately when clicked.
   - **Desktop Icons**:
     - Enlarged presets: Small (`46dp` icon / `82dp` cell), Medium default (`58dp` icon / `96dp` cell), Large (`70dp` icon / `112dp` cell), backed by sharp `128×128` cached Android icons (`8MB` LRU cap) and tighter `4dp`–`6dp` grid spacing so gaps feel compact and balanced on TV.
3. **Polished Floating Window Frame & Caption Controls**:
   - **Titlebar (`44dp` height)**: Active windows use `#2A2A2A` with a fine top sheen and elevated shadow; inactive windows gently recede to `#202020` with dimmed `#B8B8B8` text so focus hierarchy is effortless to read.
   - **Wider Windows 11 Caption Buttons (`48dp` wide × `44dp` tall)**: Clean horizontal proportions for Snap Layouts, Minimize (`—`), Maximize/Restore (`□`), and Close (`×`) with crisp `17dp` white glyphs, transparent resting state (removing the permanent red wash on Close), subtle `#3A3A3A` hover fill, and full `#E81123` red hover fill with pure white `×` on Close.
4. **Unified Single-Bar Floating Web App Windows**:
   - Eliminates the stacked `36dp` secondary toolbar row inside Web App windows (`YouTube`, `Netflix`, `Spotify`, custom installed sites, etc.).
   - Integrates compact **Back**, **Forward**, and **Reload** buttons plus a **`⋮` App Options** menu right inside the single `44dp` window titlebar (before the Snap/Min/Max/Close buttons).
   - Clicking **`⋮`** opens a crisp `#292929` menu housing **App Home**, **Zoom (`-` / `100%` / `+`)**, **Desktop / Mobile View toggle**, **Current Domain**, and **Open in Bansify Browser**—keeping every control 1 click away with maximum content area.
   - Displays a slim `2dp` accent progress hairline directly under the titlebar while pages load.
5. **Chrome-Style Bansify Browser (`#212121` Dark Mode)**:
   - **Top Tab Strip (`#181818`)**: Curved Chrome-style active tab (`#292929`) seamlessly merging into the navigation toolbar below, subtle dividers between inactive tabs, hover close `×` pill, and inline circular `+` new-tab button.
   - **Chrome Toolbar (`#292929`)**: Circular hoverable Back / Forward / Reload / Home buttons, a **full-pill Chrome Omnibox (`#1B1B1B`)** with security/search icon on the left and inline **Install Web App** + **Bookmark Star** actions tucked cleanly inside the right edge of the pill, followed by AdBlock shield, Downloads, and Chrome `⋮` menu.
   - **Slim Bookmarks Bar & Clean `#212121` New Tab Page**: Centered search pill and crisp circular speed-dial shortcuts with white labels.
6. **Accessibility Service, Real TV Volume & Global `F2`–`F12` App Shortcuts**:
   - **Settings → TV & Keyboard** displays an **Accessibility Service Status Card** (Active / Not Enabled + 1-click button to open Android Accessibility Settings) and a **Custom App Shortcuts (`F2`–`F12`)** mapper where users bind any function key (e.g., `F10`) to any Bansify app, Web App, or installed Android TV app via a searchable grouped picker.
   - Pressing a bound key works **globally from inside any app** (via `BansifyAccessibilityService`) and directly on the desktop (via `MainActivity`), while hardware volume keys and the Quick Settings slider reliably adjust Android TV media volume (`adjustStreamVolume` / `adjustSuggestedStreamVolume` + fixed-volume handling + Windows Volume OSD).
7. **Project README Documentation**:
   - Top of `README.md` prominently explains that Bansify Computer is built specifically for **Android TV / Set-Top Boxes** (installable as default Home launcher via standard Settings or ADB), and explicitly states that **TV remotes are not supported — a keyboard and mouse are mandatory**, alongside setup & shortcut guides.

---

## 3. Key Product Decisions & Trade-Offs

- **Decision 1 — Neutral `#212121` Multi-Shade System Over Blue-Tinted Mica**
  - *Chosen Approach*: Anchor the dark theme on `#212121` with deliberate neutral steps (`#171717` → `#212121` → `#292929` → `#323232` → `#3A3A3A`) and force pure `#FFFFFF` text on `onPrimary`, `onSecondary`, and primary surfaces.
  - *Why*: Eliminates dark-blue tinting and unreadable dark-text-on-accent buttons on TV displays while preserving crisp depth separation between overlapping floating windows.
  - *Alternatives Considered*: Keeping dynamic blue Mica tints (rejected—caused poor contrast and visual clash on real TV panels).

- **Decision 2 — Titlebar Action Injection for Single-Bar Web App Windows**
  - *Chosen Approach*: Extend the shared window chrome with an optional `titleBarActions` slot so Web App windows inject compact Back/Forward/Reload controls and a `⋮` dropdown directly into the single `44dp` titlebar instead of rendering a second `36dp` bar.
  - *Why*: Matches Chrome/Edge PWA desktop windows on Windows 11, reclaims vertical viewing area for video/web apps, and preserves all important features without cluttering the header.
  - *Alternatives Considered*: Auto-hiding hover toolbar (rejected—harder to discover and interferes with top website navigation bars like YouTube's search bar).

- **Decision 3 — Wallpaper Blink Fix (`indication = null`)**
  - *Chosen Approach*: Disable Material 3 ripple/hover indication on the full-screen desktop canvas while keeping per-tile hover feedback on individual icons and controls.
  - *Why*: Eliminates the full-screen background flash triggered by mouse movement and clicks without breaking click/long-click semantics.

- **Decision 4 — Accessibility Service + Desktop Fallback for Volume & `F2`–`F12` Shortcuts**
  - *Chosen Approach*: Register a focused `BansifyAccessibilityService` with `flagRequestFilterKeyEvents` to intercept `F2`–`F12` and volume keys system-wide, backed by the same persisted shortcut table inside `MainActivity` when on the desktop.
  - *Why*: Gives true global key launching and reliable Android TV audio adjustment once enabled, while still functioning gracefully on the desktop before Accessibility permission is granted.

---

## 4. Technical Architecture & Data Strategy *(Technical Reference)*

### Architecture & Component Flow

```text
┌─────────────────────────────────────────────────────────────────────────────┐
│                      Hardware Keyboard & Mouse Input                        │
└───────────────────┬─────────────────────────────────────┬───────────────────┘
                    │ Global (Any App)                    │ On Desktop
                    ▼                                     ▼
┌───────────────────────────────────────────┐ ┌───────────────────────────────┐
│  BansifyAccessibilityService              │ │ MainActivity Key Dispatcher   │
│  (flagRequestFilterKeyEvents)             │ │ (Desktop fallback + chords)   │
│  • Volume Up/Down/Mute → AudioManager     │ │ • Win/Alt/Ctrl OS shortcuts   │
│  • F2–F12 → Global Shortcut Launcher      │ │ • F2–F12 → Shortcut Launcher  │
└───────────────────┬───────────────────────┘ └───────────────┬───────────────┘
                    │ Reads live shortcut map                 │
                    ▼                                         ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│             SettingsDataStore & Shared Charcoal #212121 Theme               │
│  • customAppShortcuts (F2–F12 → sys / web / android targets)                │
│  • Neutral #171717 / #212121 / #292929 / #323232 surfaces + #FFFFFF text    │
└───────────────────┬─────────────────────────────────────────────────────────┘
                    │ Flows into DesktopViewModel & Compose UI
                    ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                       Bansify Desktop & App Surfaces                        │
│  ┌───────────────────────────────────┐  ┌─────────────────────────────────┐ │
│  │ DesktopIconsLayer                 │  │ WindowsTaskbar (56dp Charcoal)  │ │
│  │ • indication = null (zero blink)  │  │ • Wide 240–280dp Search Bar     │ │
│  │ • Core + Web + ALL Android Apps   │  │ • Full-bleed 38dp Rounded Icons │ │
│  │ • 58dp default icons, tight grid  │  │ • System Tray & Live Volume OSD │ │
│  └───────────────────────────────────┘  └─────────────────────────────────┘ │
│  ┌─────────────────────────────────────────────────────────────────────────┐ │
│  │ DesktopWindowFrame (44dp Layered Charcoal Bar + 48dp Wide Controls)     │ │
│  │  ├─ WebAppWindow: Single-bar Back/Fwd/Reload + ⋮ menu (no 2nd bar!)     │ │
│  │  ├─ BansifyBrowser: Chrome curved tabs + #292929 bar + pill Omnibox     │ │
│  │  └─ Settings: Accessibility Status Card + F2–F12 App Shortcut Mapper    │ │
│  └─────────────────────────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────────────────────┘
```

### Data Model & State
- **Custom Shortcut Bindings**: Persisted in `SettingsDataStore` as a string set (`"F10|android|com.google.android.youtube.tv|YouTube"`, `"F9|sys|BANSIFY_BROWSER|Bansify Browser"`, `"F8|web|store_spotify|Spotify"`), shared with `BansifyAccessibilityService` so edits in Settings take effect immediately without restarting the service.
- **Web App Titlebar Controller**: Lightweight per-window state holder passed between `DesktopWindowFrame`'s optional `titleBarActions` slot and `WebAppWindowContent` so the single top titlebar renders live Back/Forward enabled states, Reload, and the `⋮` options menu (Home, Zoom %, Desktop/Mobile UA, Open in Browser) while the WebView occupies 100% of the body below.
- **Volume Control Pipeline**: Unified TV-safe audio controller using `AudioManager.adjustStreamVolume(STREAM_MUSIC, ... , FLAG_SHOW_UI)` / `adjustSuggestedStreamVolume` with `isVolumeFixed` awareness, synchronized with `SystemTelemetry.volumePercent` and the Windows Volume OSD.
- **Icon Rendering Cache**: Bounded `8MB` `LruCache` rendering Android app icons up to `128×128` for crisp large desktop & taskbar tiles without memory spikes on TV boxes.

### Interactive Component & State Mapping
- **Theme Tokens**: Every surface, dialog, flyout, taskbar, browser bar, store card, explorer pane, terminal, and button reads from the `#212121`-based `MaterialTheme.colorScheme` (with hardcoded blue hex overrides removed across all screens) so pure white `#FFFFFF` text remains legible everywhere.
- **Desktop Canvas**: `combinedClickable(interactionSource, indication = null)` eliminates mouse-move/click wallpaper blinking; clicking blank space still clears selection and closes open flyouts.
- **Taskbar Search Bar**: Click triggers `toggleStartMenu(focusSearch = true)` and focuses the Start Menu search box.
- **Settings → Accessibility & Shortcut Picker**: Checks `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES` on resume, offers 1-click jump to `Settings.ACTION_ACCESSIBILITY_SETTINGS`, and provides a searchable picker modal across Bansify apps, Web Apps, and installed Android apps for `F2`–`F12`.
- **Global Shortcut Launch**: Android targets launch via `PackageManager` with `FLAG_ACTIVITY_NEW_TASK`; Bansify System/Web targets bring `MainActivity` to the foreground with launch-target intent extras handled in `onCreate` and `onNewIntent`.
- **README.md**: Top-of-file hardware notice detailing Android TV / Set-Top Box default-launcher usage (Settings or ADB), mandatory Keyboard & Mouse requirement (no TV remote support), and Accessibility shortcut instructions.
