# EssentialEdge

[![Download Latest APK](https://img.shields.io/github/v/release/zishan006/EssentialEdge?label=Download%20APK&style=for-the-badge&color=D71921)](https://github.com/zishan006/EssentialEdge/releases/latest/download/EssentialEdge.apk)
[![Releases](https://img.shields.io/badge/Releases-Changelog-111111?style=for-the-badge)](https://github.com/zishan006/EssentialEdge/releases/latest)
**Turn the Nothing Phone (3a) Lite's Essential Key into an actual hardware utility — no root, no bloat, no accidental screenshots.**

If you own a Nothing Phone (3a) Lite, you know the pain: there's a crisp physical button sitting right beneath the power key, and every time you reach for it, it fires off Essential Space or snaps a screenshot you didn't ask for.

**EssentialEdge** reclaims that button. It turns the Essential Key into a OnePlus-style ringer cycler, instant flashlight, camera trigger, or media toggle — complete with a minimalist right-bezel HUD that pulses right beside the physical key, even on the lock screen.

---

## What You Get

| Feature | How It Works |
| :--- | :--- |
| **3-Way Gesture Engine** | Independent actions for **Single Tap**, **Double Tap**, and **Long Press** with tunable timing windows. |
| **True Silent Ringer Cycle** | Cycles `Ring → Vibrate → Silent → Ring` cleanly. Uses a direct `STREAM_RING` mute + AOSP `ZenMode` bypass so **Silent actually means Silent** (no sound, no vibration, and **no unwanted Do Not Disturb**). |
| **Custom Bezel Edge HUD** | Canvas-drawn light pulse + compact monochrome capsule (`RING`, `VIBRATE`, `SILENT`) aligned to your physical button — no bulky Android volume slider blocking your screen. |
| **Works on the Lock Screen** | Renders via `TYPE_ACCESSIBILITY_OVERLAY` so visual feedback still shows while your phone is locked. |
| **Smart Trigger Scenarios** | Restrict any gesture to `Always`, `Screen On Only`, `Screen Off Only`, or `In-Call / Media Guard` (so you never accidentally mute a call). |
| **Zero Bloat** | Pure Kotlin, native Android APIs, dark monospace UI, zero tracking or ads. |

---

## Complete Setup Guide (Zero to Armed in 5 Minutes)

> **No root required. 100% reversible.**  
> You only need a PC and a USB cable once to silence Nothing's stock Essential Space listeners. After that, the app runs completely standalone on your phone.

### Step 1: Get ADB Platform Tools on Your PC

Android Debug Bridge (ADB) is Google's official command-line tool for talking to Android over USB.

1. Download **SDK Platform-Tools** directly from Google:  
   [developer.android.com/tools/releases/platform-tools](https://developer.android.com/tools/releases/platform-tools)
2. Extract the downloaded `.zip` file somewhere easy to reach (for example, `C:\platform-tools`).
3. Open a terminal inside that extracted `platform-tools` folder:
   - **Windows:** Open the `platform-tools` folder in File Explorer, click the address bar at the top, type `cmd`, and hit **Enter**.
   - **macOS / Linux:** Right-click inside the folder → **Open in Terminal** (or `cd` into it).

> **Windows PowerShell users:** If you use PowerShell instead of Command Prompt (`cmd`), prefix every command below with `.\` (e.g., `.\adb devices` instead of `adb devices`). On macOS/Linux, use `./adb`.

---

### Step 2: Enable USB Debugging & Connect Your Phone

1. On your Nothing Phone, go to **Settings → About phone**.
2. Tap the **Nothing OS banner** (or **Build number**) **7 times** until it asks for your PIN and says *"You are now a developer!"*
3. Go back to **Settings → System → Developer options**.
4. Toggle **USB debugging** **ON**.
5. Plug your phone into your PC using a **data-capable USB cable** (some cheap charging cables don't carry data).
6. In your PC terminal, run:

```bash
adb devices
```

7. Look at your phone screen — an **"Allow USB debugging?"** popup will appear. Check **Always allow from this computer** and tap **Allow**.
8. Run `adb devices` again. You should see your device serial followed by `device` (not `unauthorized`).

---

### Step 3: Turn Off Stock Essential Space (Don't Skip the Reboot!)

Nothing OS doesn't let you turn off the Essential Key from Settings, and the recorder service stays locked in the background. If you don't turn these off first, stock Essential Space will fight EssentialEdge every time you press the key.

First, check which Essential packages are installed on your firmware:

```bash
# Windows (CMD / PowerShell)
adb shell pm list packages | findstr essential

# macOS / Linux
adb shell pm list packages | grep essential
```

You'll typically see up to three packages:
- `com.nothing.ntessentialspace`
- `com.nothing.ntessentialrecorder`
- `com.nothing.essentialintelligence`

#### Try the Soft Disable First
```bash
adb shell pm disable-user --user 0 com.nothing.ntessentialspace
adb shell pm disable-user --user 0 com.nothing.ntessentialrecorder
adb shell pm disable-user --user 0 com.nothing.essentialintelligence
```

#### Still Firing Screenshots or Essential Space? Use the Clean Removal
On several Nothing Phone (3a) Lite builds, `disable-user` isn't enough — the OS keeps the button listener alive in memory and ignores the disable flag. If pressing the Essential Key still triggers anything, run these instead:

```bash
adb shell pm uninstall -k --user 0 com.nothing.ntessentialspace
adb shell pm uninstall -k --user 0 com.nothing.ntessentialrecorder
adb shell pm uninstall -k --user 0 com.nothing.essentialintelligence
```

*(Don't worry if one of the three prints `not installed for 0` — firmware versions vary slightly. And don't worry about breaking anything: `--user 0` only hides the app for your user profile while keeping the system copy untouched.)*

#### Flush Cached Key Listeners with a Reboot
This step is crucial — Android caches active hardware listeners until restart:

```bash
adb reboot
```

Once your phone boots back up, press the physical **Essential Key**. Nothing should happen. **Silence = success.** Your button is now a blank canvas.

---

### Step 4: Install EssentialEdge

#### Option A: Install the APK (Fastest)
1. Download the latest **[EssentialEdge.apk](https://github.com/zishan006/EssentialEdge/releases/latest/download/EssentialEdge.apk)** (or view all versions on the **[Releases page](https://github.com/zishan006/EssentialEdge/releases/latest)**).
2. Either tap the `.apk` on your phone to install it, **or** install it straight over USB while your phone is still plugged in:

```bash
adb install EssentialEdge.apk
```

#### Option B: Build from Source
1. Clone the repo and open it in **Android Studio**:
   ```bash
   git clone [https://github.com/zishan006/EssentialEdge.git](https://github.com/zishan006/EssentialEdge.git)
   ```
2. Select your connected Nothing Phone in the top toolbar and hit **Run (▶)**.

---

### Step 5: Grant Permissions & Beat Android's "Restricted Setting" Block

Open **EssentialEdge** on your phone and scroll down to **SYSTEM PERMISSIONS**. Grant all three:

1. **Display Over Other Apps** → Toggle **ON**.
2. **Do Not Disturb Policy** → Toggle **ON** *(Android requires this permission to let any app switch the phone into Silent mode).*
3. **Accessibility Key Engine** → Enable **EssentialEdge Key Engine**.

#### Hit with Android's "Restricted setting" Popup?
Because EssentialEdge is sideloaded outside the Play Store, Android 13+ locks its Accessibility toggle by default. You have two quick ways to unlock it:

- **On your phone:** Go to **Settings → Apps → EssentialEdge**, tap the **3 dots (⋮)** in the top-right corner → **Allow restricted settings**, enter your PIN, then go back and enable **EssentialEdge Key Engine**.
- **Instant ADB cheat code (if still plugged in):**
  ```bash
  adb shell appops set com.zishan.essentialedge ACCESS_RESTRICTED_SETTINGS allow
  ```

Return to **EssentialEdge**. The top bar should now show a red dot and **ARMED**.

---

### Step 6: Keep It Alive & Calibrate the Edge

1. **Stop Nothing OS from killing it overnight:**  
   Go to **Settings → Apps → EssentialEdge → App battery usage** and set it to **Unrestricted**.
2. **Line up the bezel animation:**  
   In EssentialEdge, drag the **Right Bezel Y-Offset** slider (around `54%–55%` on the Phone 3a Lite) and tap **PREVIEW EDGE PULSE** until the glowing bar sits dead-center next to your physical Essential Key.
3. **Map your gestures:**  
   Tap **SINGLE TAP**, **DOUBLE TAP**, or **LONG PRESS** to pick your action, trigger condition, and bezel pulse color.

You're done. Unplug your cable and enjoy a button that actually does what you want.

---

## Troubleshooting

**`adb devices` shows nothing (blank list)**
- Swap to a different USB cable (many cables are power-only) or try another USB port.
- Switch the phone's USB mode from *No data transfer* to **File Transfer (MTP)**.
- On Windows, install Google's [USB Driver](https://developer.android.com/studio/run/win-usb) if the phone shows a yellow warning icon in Device Manager.

**App says ARMED, but pressing the Essential Key does nothing**
- Make sure no other Accessibility remapper (like Key Mapper or Button Mapper) is turned **ON** — whichever service grabs the key first swallows it.
- Check if your phone/firmware reports a different hardware code:
  ```bash
  adb logcat -s ESSENTIAL_KEY
  ```
  Press the Essential Key once. On the Nothing Phone (3a) Lite, you'll see `keyCode=0 scanCode=250`. If your device logs a different number, update `DEFAULT_TARGET_KEY_CODE` and `DEFAULT_TARGET_SCAN_CODE` in `PrefsRepository.kt` and rebuild.

**App stopped responding after a reboot or overnight**
- Double-check **App battery usage** is set to **Unrestricted**, and confirm **EssentialEdge Key Engine** is still toggled **ON** in Accessibility settings.

---

## Want Stock Essential Space Back?

Changed your mind? Everything you did is completely reversible in 15 seconds over ADB:

```bash
adb shell cmd package install-existing com.nothing.ntessentialspace
adb shell cmd package install-existing com.nothing.ntessentialrecorder
adb shell cmd package install-existing com.nothing.essentialintelligence

adb shell pm enable com.nothing.ntessentialspace
adb shell pm enable com.nothing.ntessentialrecorder
adb shell pm enable com.nothing.essentialintelligence

adb reboot
```

---

## Under the Hood

```text
app/src/main/java/com/zishan/essentialedge/
├── data/
│   └── PrefsRepository.kt            # SharedPreferences for mappings, timings, Y-offset & scanCode
├── model/
│   └── Models.kt                     # Gesture, task, scenario, color & overlay feedback models
├── overlay/
│   ├── EdgeGlowView.kt               # Canvas bezel glow + animated speaker/vibrate HUD capsule
│   └── EdgeOverlayController.kt      # WindowManager controller (TYPE_ACCESSIBILITY_OVERLAY)
├── service/
│   ├── ActionExecutor.kt             # Ringer/True-Silent bypass, Camera2 torch, media, camera & haptics
│   └── EssentialKeyService.kt        # AccessibilityService key filter & gesture state machine
└── ui/
    ├── GestureConfigBottomSheet.kt   # Per-gesture task, scenario & color picker sheet
    └── MainActivity.kt               # Config UI, calibration sliders & permission checks
```

---

Developed by **[Zishan](https://github.com/zishan006)**

## Installation Note

> **Note (Google Play Protect):** Because EssentialEdge uses an AccessibilityService to intercept the hardware key, Play Protect may block direct APK installs from a browser in some regions (including India). To install it cleanly:
> - **Recommended (via ADB):** Run `adb install EssentialEdge.apk` from your PC.
> - **On-device:** Open **Play Store → Profile → Play Protect → Settings (⚙)**, temporarily toggle **Scan apps with Play Protect** off, install the APK, and toggle it back on.

---

## Feedback & Support

If you run into any issues while installing or setting up EssentialEdge, please feel free to email me at **[zishanbijapur06@gmail.com](mailto:zishanbijapur06@gmail.com)** or open an issue on **[GitHub Issues](https://github.com/zishan006/EssentialEdge/issues)**.

I'd also love to hear your feedback and feature ideas to help improve the app in future updates!
