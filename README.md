# Bansify Computer

> **BUILT SPECIFICALLY FOR ANDROID TV & SET-TOP BOXES — KEYBOARD & MOUSE REQUIRED**
>
> **Bansify Computer** (`com.bansify.computer`) is a Windows 11-style Android desktop launcher engineered specifically for **Android TVs and Android TV Set-Top Boxes** where it is configured as the **Default Home Launcher** (either via normal APK installation + Android Settings → *Default Home App*, or via ADB).
>
> **Important Input Requirement:** Although Bansify Computer is built for Android TV / Set-Top Boxes, **it is NOT compatible with standard TV remotes** (D-Pad navigation is not supported for desktop window management). **A physical USB/Bluetooth Keyboard and Mouse are strictly required** to operate this launcher properly.

---

## Setting Bansify Computer as Default Home Launcher

### Option 1: Normal Install + Android Settings
1. Install the Bansify Computer APK on your Android TV or Set-Top Box.
2. Open **Android Settings → Apps → Default Apps → Home App** (or open **Bansify Settings → System & Launcher → Set as Default Launcher**).
3. Select **Bansify Computer**.

### Option 2: Set as Default Launcher via ADB (for TVs / Set-Top Boxes that hide Default Home settings)
Connect via ADB from a PC (`adb connect <TV_IP>:5555`) and run:

```bash
adb shell cmd package set-home-activity com.bansify.computer/.MainActivity
```

*(Tip: Always keep an alternate launcher installed or ADB access available before changing your default Home activity.)*

---

## Enabling Accessibility Service (TV Volume Keys & Global F2–F12 App Shortcuts)

To allow **hardware keyboard Volume Up / Volume Down / Mute** keys to adjust Android TV audio reliably—and to launch your custom **F2–F12 App Shortcuts** globally even while another Android app is open:

1. Open **Bansify Settings → TV & Keyboard**.
2. Click **Enable Accessibility Service** (opens Android *Accessibility Settings*).
3. Find **Bansify Computer (TV Volume & Shortcuts)** and switch it **ON**.
4. Return to **Bansify Settings → TV & Keyboard** to map any key from **F2 to F12** (e.g., `F10` → YouTube, Chrome, Bansify Browser, or any installed Android/Web app).

---

## Key Features

- **Unified `#212121` Charcoal Dark Desktop** with crisp white typography, frosted taskbar, and layered floating windows.
- **All Installed Apps on Desktop**: Automatically displays Bansify built-in apps, installed Web Apps, and all installed Android & Android TV apps directly on your desktop with drag-and-drop positioning.
- **Chrome-Style Bansify Browser**: Multi-tab browsing, Incognito tabs, Ad & Popup Blocker, Downloads Manager (`C:\Downloads`), and 1-click *Install Website as Desktop App*.
- **Single-Bar Floating Web App Windows**: Compact navigation + `⋮` Options menu integrated cleanly into the window titlebar.
- **Global Custom Function-Key Shortcuts (`F2`–`F12`)** & **TV Volume Control** via `BansifyAccessibilityService`.
- **Smart TV Display Calibration**: Overscan safe-area padding, global display scaling (`80%–150%`), Night Light, and OLED-safe ambient screensaver.

---

## Keyboard & Mouse Shortcuts

| Shortcut | Action |
| :--- | :--- |
| **Meta (Windows Key) / `F1`** | Toggle Start Menu & Search |
| **`F2` – `F12`** | Launch custom user-assigned app (works globally via Accessibility & on Desktop) |
| **Volume Up / Down / Mute** | Adjust TV audio & display Volume OSD |
| **`Win + R` / `Ctrl + R`** | Open Classic Run Command Dialog |
| **`Win + V` / `Ctrl + Shift + V`** | Open Clipboard History |
| **`Alt + Tab` (then `Enter`)** | Visual Window Switcher |
| **`Win + Left / Right / Up / Down`** | Snap Left, Snap Right, Maximize, or Minimize active window |
| **`Win + D` / `Ctrl + Alt + D`** | Show Desktop (Minimize / Restore all windows) |
| **`Ctrl + Shift + D`** | Task View & Virtual Desktops |
| **`Win + L` / `Ctrl + Alt + L`** | Lock Computer Screen |
| **`Alt + F4` / `Ctrl + W`** | Close focused window |
| **Right-Click (Mouse)** | Context menus on Desktop, Icons, Window Titlebars & Taskbar |
| **`Escape`** | Dismiss open menus, flyouts, or screensaver |
