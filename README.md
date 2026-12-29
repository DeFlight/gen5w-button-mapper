# Gen5W Button Mapper

Choose what your car's buttons do, on Hyundai, Kia and Genesis cars with a Gen5W head unit: as an [HMG-API](https://github.com/Open-HMG/HMG-API) mod or as a NEMESIS package on its own. On the car it's called **Button Mapper**. Every button gets two choices: one for a short **press** and one for a **hold** (about 0.8 s). Each can open a CarPlay or Android Auto screen, send a media key, start the car's voice recognition, control the head-up display, change the climate and the seat heat and ventilation, open any screen on the car, or stay what the car does on its own (**Default**, which is where everything starts).

By DeFlight, LLC.

[![Donate with PayPal](https://img.shields.io/badge/Donate-PayPal-0070BA?logo=paypal&logoColor=white)](https://paypal.me/deflight) [![Sponsor on GitHub](https://img.shields.io/badge/Sponsor-GitHub-EA4AAA?logo=githubsponsors&logoColor=white)](https://github.com/sponsors/DeFlight)

> [!NOTE]
> **Two versions, same Button Mapper.** Install **one**, not both:
> - **With HMG-API:** the HMG-API mod, with its Button Mapper tile in the app menu.
> - **NEMESIS only:** a NEMESIS package that needs no HMG-API. Open it with **Launch** in NEMESIS Manager.
>
> **Wireless CarPlay and Android Auto must come from the same mod manager:** with the HMG-API version, HMG-API's [Wireless CarPlay + Android Auto](https://github.com/Open-HMG/hmgapi-wireless-cp-aa) mod; with the NEMESIS-only version, NEMESIS's **Enable Wireless Features** and **Enhanced Phone Projection**. See [Requirements](#requirements) and [Install](#install).

> [!NOTE]
> **CarPlay and Android Auto.** Pick the phone with the **CarPlay | Android Auto** switch at the top of the setup screen. Android Auto can't open an app by name (the car can only ask for its navigation, media or phone screen, which opens the last app used), so app choices and Custom are CarPlay only. Car, Climate, seat, Seek, Tune and Preset choices work whatever phone you use, or with none.

![The Button Mapper setup screen](docs/img/setup-screen.png)

## Contents

- [What you can set](#what-you-can-set)
- [The setup screen](#the-setup-screen)
- [Profiles](#profiles)
- [The star buttons ☆ ★](#the-star-buttons--)
- [What each choice does](#what-each-choice-does)
- [Buttons that can't be set](#buttons-that-cant-be-set)
- [Good to know](#good-to-know)
- [Requirements](#requirements) · [Compatibility](#compatibility) · [Install](#install)
- [Support](#support)

## What you can set

| Where | Buttons |
|---|---|
| ☆ ★ Star buttons | Head Unit ☆, Steering Wheel ★ |
| Head unit | HOME, MAP, NAV, MEDIA, RADIO, PHONE, SETUP, SEEK UP/DOWN, TUNE UP/DOWN, TUNE (the knob pushed in) |
| Steering wheel | MODE, CALL, VOICE, MUTE, SEEK UP/DOWN (the ∧ ∨ buttons), VOLUME UP/DOWN (NEMESIS-only version) |
| Overhead | POI, CONNECT (Bluelink / Kia Connect) |

Not every car has every button. **Choose my buttons** (below) lets you keep only yours.

> [!NOTE]
> **TUNE (the knob pushed in):** with HMG-API, once TUNE's press or hold is set, pushing the knob no longer picks items in lists, because HMG-API hands the car that press late and the list never gets it. Other mods that open on a TUNE hold (such as Precondition or Tilepad) can't share it: HMG-API gives the hold to one mod. Left on Default, TUNE works as usual.

**Press and Hold are separate.** For each button you can change the press, the hold, both, or neither. For example, MAP's press could open CarPlay Maps while its hold still does what the car does. Setting a Hold replaces the car's own hold for that button. The button's short press then reaches the car when you let go, a fraction of a second later than usual.

## The setup screen

Open the **Button Mapper** tile in the car's app menu (NEMESIS only: **Launch** on Gen5W Button Mapper in NEMESIS Manager). Every change saves at once; there's no Apply and no restart.

- **My buttons | All buttons** (top of the screen): My buttons shows the buttons you chose. All buttons shows every button your car's model can have, and you can set any of them from there. Until you've chosen your buttons, All buttons shows.
- **Choose my buttons:** every button your model can have, each with a checkbox. Tap a card to check or uncheck it, or press the button on the car (with HMG-API, hold the ☆ ★ buttons; their press belongs to the car, see below). While choosing, your presses go to the setup screen, so pressing a button won't take you away from it.
  - **Done:** the checked buttons become My buttons. Unchecked buttons go back to Default and leave My buttons.
  - **Cancel** (or leaving the screen, or 5 minutes without a tap): nothing changes.
- **A button's card** has a **Press** row and a **Hold** row. Tap a row to pick what it does. The icon and the small tag on the right show what it's set to.

  ![Picking what a press does](docs/img/picker.png)

- **✕** at the top right of a card (My buttons) removes that button. It asks first, then sets the button's press and hold back to Default and takes it out of My buttons. All buttons still lists it.
- **Reset all to Default** puts every button's press and hold back to what the car does, for the profile you're editing. It asks first.
- **CarPlay | Android Auto:** which phone's choices the picker shows. A button keeps what it's set to when you switch; a CarPlay choice works while CarPlay is connected, an Android Auto choice while Android Auto is connected.
- The screen follows the car's day and night display.

A button set to anything other than Default always shows in My buttons. Choices made from All buttons are kept until you change them; only ✕, unchecking it in Choose my buttons, or Reset all puts a button back to Default.

## Profiles

Each of the car's user profiles (Profile 1, Profile 2 and Guest) has its own buttons and its own My buttons.

- **The chip next to the title** shows the profile you're editing, with its name and picture from the car. **IN USE** marks the profile whose buttons are working now. Tap the chip to pick a profile to edit.
- **Follow the car's profile** (in the same pop-out, on by default): when the car switches profile, that profile's buttons take over. With it off, the profile you pick stays in use.
- **Editing a profile that isn't in use:** an orange bar says so, with:
  - **Copy [profile]'s buttons:** replaces this profile's buttons and My buttons with the in-use profile's. It asks first.
  - **Use now:** this profile's buttons take over now. With Follow on, the car's next profile switch changes it again.
- **Pictures:** a picture synced from the phone app shows. A profile using one of the car's own pictures shows its first letter instead; the car doesn't give out those pictures.
- The first time Button Mapper starts, everything belongs to the profile the car is on.

## The star buttons ☆ ★

Most cars have two star buttons: **☆ on the head unit** and **★ on the steering wheel**.

**NEMESIS only:** the stars work like every other button. Set their **Press** and **Hold** in Button Mapper. The car's own star setting (Setup → Button → Custom Button ☆ / ★) is used only for a press left on Default. The rest of this section is about the HMG-API version.

**With HMG-API**, they work differently from every other button, because of how the car and HMG-API handle them:

**The press of a star is chosen in the car's own settings, not in Button Mapper.** The car decides what a star press does, in its Button settings (Setup → Button → Custom Button ☆ / ★). Button Mapper adds two entries to that list:

- **Button Mapper: Head Unit ☆**
- **Button Mapper: Steering Wheel ★**

To make a star's press do what you set in Button Mapper:

1. In the car's Button settings, set that star to the matching Button Mapper entry. Both entries show on both stars' lists, so pick the one for that star.
2. In Button Mapper, set that star's **Press** row.

If the car's setting for a star is anything else (Navigation, Phone, and so on), the star does that and the Button Mapper **Press** row has no effect.

**The hold of a star is set in Button Mapper.** It works like every other button's hold. Setting it replaces the car's own hold, which normally opens that star's settings screen. You can still reach those settings from Setup → Button.

Every choice works for a star's press, including Seek, Tune and Preset, which the car's home menu sends for it.

## What each choice does

**CarPlay** (needs a phone connected):

| Choice | What it does |
|---|---|
| Home Button | CarPlay's own home button: from an app to the Dashboard, from the Dashboard to the app grid |
| Back | One step back in the CarPlay app on screen |
| Maps, Music, Now Playing, Podcasts, Audiobooks, Phone, Messages, Calendar, Settings | That CarPlay screen |
| Siri | Starts Siri, as the steering wheel's voice button does |

**Other CarPlay apps** (needs a phone connected): Spotify, Tidal, Audible, Pandora, Amazon (Amazon Music), YouTube (YouTube Music), Waze, Google Maps, WhatsApp and Claude, if the app is on the iPhone. They show a generic icon; the apps' logos belong to their owners.

**Media keys:**

| Choice | What it does |
|---|---|
| Play/Pause, Next, Previous | CarPlay's media keys (needs a phone connected) |
| Seek Up / Seek Down | The car's own SEEK press, in whatever is playing: radio, USB, Bluetooth or CarPlay. Works without a phone |
| Tune Up / Tune Down | The car's own TUNE press. Works without a phone |
| Preset Up / Preset Down | The steering wheel's ∧ / ∨ press. In the radio this changes presets or seeks, depending on the car's own ∧ / ∨ setting. Works without a phone |

Play and Pause can't be separate choices. When CarPlay connects, the car tells the phone either "Play/Pause toggle" or "separate Play and Pause", never both. The phone ignores the separate ones, so Button Mapper uses the toggle.

**Android Auto** (needs Android Auto connected; pick **Android Auto** on the switch):

| Choice | What it does |
|---|---|
| Home, Back | Android Auto's own home and back |
| Navigation, Media, Phone | That Android Auto screen, with the last app used for it |
| Assistant | Starts Google Assistant, as the steering wheel's voice button does |
| Play/Pause, Play, Pause, Next, Previous | Android Auto's media keys |

![The picker on the Android Auto side](docs/img/picker-android-auto.png)

Screens (Home, Back, Navigation, Media, Phone, Assistant) bring Android Auto onto the screen first. On the Android Auto side, **Media keys** also has the car's Seek, Tune and Preset.

**Car** (works without a phone):

| Choice | What it does |
|---|---|
| Home | The car's own HOME button |
| Launcher | Android's home screen: a replacement home screen (for example a Gen5WLauncher theme) if one is set, else the car's own |
| Back | The car's own back, like the ‹ at the top left of the screen |
| Answer | The car's own Call button press: answers an incoming call; during a call it does what the car's Call button does (holds or switches calls, or on some cars ends the call) |
| Reject/End | Rejects an incoming call or ends the current one. It sends the car's own end-call command, which the car passes to CarPlay. Tested with CarPlay and Android Auto calls; with only Bluetooth, untested |
| Voice | The car's own Voice button press: starts the car's voice recognition, also with CarPlay or Android Auto connected. For Siri or Google Assistant, pick **Siri** (CarPlay) or **Assistant** (Android Auto) |
| HUD On/Off | Turns the head-up display off, or back on, as the car's Vehicle Settings does: the Enable switch (Ioniq 6), or on an AR HUD (EV6) Display mode Off, then back to the mode it was in |
| HUD AR/Std | AR HUDs only (EV6): switches the HUD's Display mode between Augmented reality and Standard. On a HUD without AR it does nothing |
| HUD Bright | The HUD's brightness one level up, as Vehicle Settings' brightness setting does (the car has 20 levels; stops at the top) |
| HUD Dim | The HUD's brightness one level down (stops at the bottom) |
| Car app | A screen on the car, picked from a list (see below) |

> [!NOTE]
> **The HUD choices may not work on your car.** They're made from the Vehicle Settings app of a US Ioniq 6 and a US EV6 (firmware 260507), and tested on those two. Other cars with a HUD probably work the same way, but haven't been checked. If one does nothing, `bmd.log` (NEMESIS only) or the HMG-API app's log says why, for example `not on this car`. Please [report it](../../issues/new?template=bug-report.yml) with your car and the log.

**Climate** (works without a phone): the front climate, as the car's own climate screen sets it.

| Choice | What it does |
|---|---|
| Temp Up / Temp Down | The driver's temperature one step up or down (the car's own step: 0.5 °C or 1 °F) |
| Pass. Up / Pass. Down | The passenger's temperature one step up or down |
| Fan Up / Fan Down | The fan one level up or down (Fan Down from level 1 turns the climate off, as the car's fan control does) |
| AUTO | The car's AUTO button |
| Climate Off | Turns the climate off |
| A/C | A/C on or off |
| Recirc | Recirculation on or off |
| Defrost | The front windshield defrost on or off |
| HEAT | The HEAT button on cars that have it (EVs) |
| SYNC | SYNC on or off: both sides at the driver's temperature |
| Driver Only | Driver Only on or off, on cars that have it |
| Wheel Heat | The steering wheel heat on or off, like the car's own wheel-heat button |

**Driver seat** and **Passenger seat** (work without a phone): Heat High, Heat Med, Heat Low, Vent High, Vent Med, Vent Low and Seat Off: that seat's heat or ventilation set to that level, or off.

**Rear seats** (work without a phone): Left High, Left Med, Left Low, Left Off, Right High, Right Med, Right Low and Right Off: that rear seat's heat.

> [!NOTE]
> **The Climate and seat choices may not work on your car.** They send what the car's own climate screen sends, through the car's climate and settings services, and were checked on a US Ioniq 6 (firmware 260507). A car whose climate service says the head unit may not change the climate gets nothing sent. A/C, Recirc, Defrost, HEAT, SYNC, Driver Only and the fan need the car to report its climate first: until it has, they do nothing. A seat with two heat levels may not take Med, and a seat without heat or ventilation does nothing. If a choice does nothing, `bmd.log` (NEMESIS only) or the HMG-API app's log has a `climate:` or `seat:` line saying why. Please [report it](../../issues/new?template=bug-report.yml) with your car and the log.

**Car app** list:

- **Common:** the car's home menu items in its own order and names (Map, Radio, Media, Navigation Menu, Voice Memo, User's Manual, HD Radio Data, Quiet Mode, Hyundai Pay, Apple CarPlay, Warmer/Ventilation, Climate, Notifications, EV, Phone, Bluelink, Valet Mode, Setup), then the settings screens, NEMESIS Manager, HMG-API and Button Mapper. Only what's installed on your car shows.
- **Added apps:** apps installed on top of the car's software, such as other mods' apps (for example Comfort & Startup). Found automatically.
- **Other apps:** everything else, behind a tap.

They open the way the car's home menu opens them.

**More:**

| Choice | What it does |
|---|---|
| CarPlay: Custom | A CarPlay app by the link name you type in the box, for example `calshow` for Calendar. Leave off the trailing `:`; capital letters are kept. If the phone doesn't know the name, nothing happens |
| Default | What the car does with that press, as if Button Mapper weren't installed |

## Buttons that can't be set

Only the buttons on the setup screen can be set, in both versions. Every other button always does what the car does: the HMG-API version never takes it, and the NEMESIS-only service passes it on to the car untouched.

| Button | Why |
|---|---|
| **Head unit volume** (the knob) | Left alone on purpose, so you always have volume control. The steering wheel's VOLUME UP/DOWN can be set with the NEMESIS-only version: the wheel and the head unit send the same volume key to Android, so HMG-API can't tell them apart; the NEMESIS-only service reads which button it was. Left on Default, they work as usual |
| **Power** | Left alone on purpose. HMG-API also never lets a mod take it |
| **SOS** (overhead emergency call) | Left alone on purpose, so your emergency call always works. HMG-API also never lets a mod take it |
| **N1 / N2 and N Grin Shift** (N cars) | They don't reach the head unit as button presses. An Elantra N's button log showed no presses from them, and none of the 187 car models' button lists on that software has them. They go to the car itself, so no mod can use them |
| **Drive mode, climate panel buttons, POI CALL, TMU CALL and anything else not on the setup screen** | Either they aren't in the head unit's button list, or they aren't among the buttons Button Mapper knows, so it can't set them |

HOME **can** be set. If you change it, the ⌂ at the top of the screen still takes you home.

## Good to know

- **With no phone connected,** a press set to a CarPlay or Android Auto choice does what the car does (Default). It works again as soon as that phone connects. Car, Seek, Tune and Preset choices work either way.
- **NEMESIS:** three presses of **NAV** within 1.5 s of each other still open NEMESIS Manager, whatever NAV is set to.
- **Home Button, Back and Play/Pause** (CarPlay and Android Auto) need a fresh phone connection after installing (unplug and replug, or turn CarPlay or Android Auto off and on). The car tells the phone which buttons it has only when the phone connects.
- **Settings** are changed only on the Button Mapper screen. The HMG-API version keeps them in HMG-API (they aren't on the mod's page in the HMG-API app); the NEMESIS-only version in its own service. The first time the NEMESIS-only version starts, it copies the HMG-API version's buttons if they're still on the car.
- **Only one version at a time.** The NEMESIS-only package won't install over the HMG-API mod, and stays idle if the HMG-API mod is on the car.

## Requirements

**Both versions:**

- A Hyundai, Kia or Genesis with a **Gen5W** navigation head unit.
- **CarPlay working** on the car for the CarPlay choices, or **Android Auto** for the Android Auto choices. Wired needs nothing more.

**With HMG-API:**

- **[HMG-API](https://github.com/Open-HMG/HMG-API)** installed ([Installing HMG-API](https://github.com/Open-HMG/HMG-API/wiki/Installing-HMG-API)). After a car firmware update, HMG-API has to be installed again.
- A **hook map for your car's firmware** in HMG-API (HMG-API's Car Report shows whether there is one). Without one, buttons still open CarPlay from the car's own screens. But nothing works inside CarPlay, Home Button, Siri, the media keys and Back don't work, and some car screens (Climate, Valet Mode, Notifications) won't open.
- **For wireless CarPlay and Android Auto:** HMG-API's [Wireless CarPlay + Android Auto](https://github.com/Open-HMG/hmgapi-wireless-cp-aa) mod. Not NEMESIS's Enhanced Phone Projection: it changes the car's CarPlay and Android Auto apps, so HMG-API's map no longer fits them and Button Mapper's CarPlay and Android Auto hooks turn off.
- **NEMESIS** only for the three-press NAV shortcut.

**NEMESIS only:**

- **NEMESIS 1.17 or newer.** After a car firmware update, NEMESIS has to be installed again.
- No HMG-API and no hook map: NEMESIS fits Button Mapper's changes to the car's own CarPlay and Android Auto apps when it installs.
- **For wireless CarPlay and Android Auto:** NEMESIS's **Enable Wireless Features** and **Enhanced Phone Projection**, from the NEMESIS Package Store. Not HMG-API's Wireless mod: Button Mapper's changes to the car's CarPlay and Android Auto apps make HMG-API turn that mod's hooks off (wireless and EV routing stop working).

## Compatibility

**Tested:**

| Car | Firmware | Version |
|---|---|---|
| 2025 Hyundai Ioniq 6 Limited (US) | CEEV.USA.0000.V015.012.260507 | With HMG-API 1.1.0-rc.4 |
| 2025 Hyundai Ioniq 6 Limited (US), wireless with Enhanced Phone Projection 3.1.1 | CEEV.USA.0000.V015.012.260507 | NEMESIS only |
| Kia EV6 (US), Android Auto (Home, Back, Play/Pause, calls) | 260507 | With HMG-API |
| Kia EV6 GT-Line (US), AR HUD (HUD On/Off, HUD AR/Std) | 260507 | NEMESIS only |

**Should work on** other cars that meet the requirements above. The Common list in Car app follows the US Ioniq 6's home menu. On other cars, items whose app isn't installed don't show, and the rest are under Other apps.

Tried it on another car, or something doesn't work? Please [report a bug](../../issues/new?template=bug-report.yml) or [say it works on your car](../../issues/new?template=works-on-my-car.yml). The forms ask for your car and its software, the versions and, for a bug, what each button did and the Button Mapper log: a screenshot from the HMG-API app, or `bmd.log` from NEMESIS Manager's Logs with the NEMESIS-only version.

## Install

Pick **one** version. Download its files from [Releases](../../releases).

| File | Version | For |
|---|---|---|
| `gen5w-button-mapper-v<version>-hmgapi-usb.zip` | With HMG-API | installing from the HMG-API app with a USB drive |
| `gen5w-button-mapper-v<version>.zip` | With HMG-API | the signed mod on its own |
| `gen5w-button-mapper-v<version>-nemesis-only-usb.zip` | NEMESIS only | installing from NEMESIS with a USB drive |
| `gen5w-button-mapper-v<version>-nemesis-only-package.zip` | NEMESIS only | the NEMESIS package itself, for the Package Store or `nemesis install`. Not for unzipping onto a drive |

### With HMG-API

Install [HMG-API](https://github.com/Open-HMG/HMG-API/wiki/Installing-HMG-API) first. For wireless CarPlay or Android Auto, use HMG-API's [Wireless CarPlay + Android Auto](https://github.com/Open-HMG/hmgapi-wireless-cp-aa) mod.

1. Unzip `gen5w-button-mapper-v<version>-hmgapi-usb.zip` onto the top level of a FAT32 or exFAT USB drive, so the drive has `HMGAPI/updates/gen5w-button-mapper-v<version>.zip`.
2. Plug the drive into the car and install the mod from the updates page in the HMG-API app.
3. Tap **Apply changes**.
4. **Restart the head unit**, so the **Button Mapper** tile and the star button entries show up.
5. For the stars, set them in the car's Button settings too (see [The star buttons](#the-star-buttons--)).

To remove it, use **Remove** on Gen5W Button Mapper in the HMG-API app.

### NEMESIS only

No HMG-API needed. If the HMG-API version is installed, remove it first. For wireless CarPlay or Android Auto, install NEMESIS's **Enable Wireless Features** and then **Enhanced Phone Projection** first, and remove HMG-API's Wireless mod.

1. Unzip `gen5w-button-mapper-v<version>-nemesis-only-usb.zip` onto the top level of a FAT32 or exFAT USB drive, so the drive has `NEMESIS.data` and the `packages` folder at its top level. Keep only one NEMESIS package on the drive.
2. Once Android is up, plug the drive into the car and confirm the install of "Gen5W Button Mapper". It takes a while: NEMESIS rebuilds the car's CarPlay and Android Auto apps with Button Mapper's changes. Leave the car on and the driver's door closed until it's done.
3. Restart the head unit if it asks, then take the drive out. Open Button Mapper with **Launch** on Gen5W Button Mapper in NEMESIS Manager.

To remove it, uninstall the package in NEMESIS Manager. That also puts the car's CarPlay and Android Auto apps back as they were.

### After installing

1. Open Button Mapper, tap **Choose my buttons**, and set what each button does.
2. Reconnect the phone once (unplug and replug, or turn CarPlay off and on).

Updates install the same way and keep your settings. Removing Button Mapper puts every button back to what the car does.

## How it works

The two versions do the same things in different ways.

**With HMG-API:**

- HMG-API's button mapping catches each press or hold you've set and hands it to the mod's app, which does your pick. Presses left on Default aren't caught at all.
- **CarPlay:** a hook in the car's CarPlay app (`com.daudio.app.dipo`) asks the phone for the chosen screen, the same call the car makes for its own CarPlay shortcuts. It also tells the mod when a CarPlay session starts and ends.
- **Home Button and Back (CarPlay):** the car normally tells the phone it has only play/pause and previous/next buttons. The mod adds Home and Back to that list when CarPlay connects.
- **Play/Pause:** the car declares separate Play and Pause buttons, which the phone ignores. The mod declares the Play/Pause toggle instead.
- **Next / Previous Track:** sent through the CarPlay app's own media commands.
- **Seek, Tune, Preset, and Home, Answer and Voice (Car):** HMG-API makes the car see that button pressed.
- **Car app and Back (Car):** a hook in the car's home menu opens the screen as the menu itself does. The menu runs as the car's system, which some car screens require. Climate, Valet Mode, Notifications and Hyundai Pay are opened by the same signals the menu sends for them.
- **HUD On/Off, HUD AR/Std, HUD Bright and HUD Dim:** the same hook asks the car's settings service (USM) for the HUD's type, state or brightness level and sends the next one, with the values the car's own Vehicle Settings uses.
- **Launcher:** the app opens Android's home screen, as Android's own Home does.
- **Climate:** the same hook sends the choice to the car's climate service (DATC) with the values its own climate screen uses; A/C, Recirc, Defrost, HEAT, SYNC, Driver Only and the fan first read the climate's state from that service.
- **Seats and Wheel Heat:** the same hook sets the seat's level through the car's settings service (USM), and presses the car's own wheel-heat button there.
- **Choose my buttons:** the app reads the car's button list (its key layout) to know which buttons the model can have, then keeps the ones you check.
- **Profiles:** a hook in the car's home menu hears the car's profile switch (its user profile service) and tells the app, which puts the old profile's buttons away and brings the new one's up. Names and pictures come from the same service.

**NEMESIS only:**

- **The buttons:** Button Mapper's own service, run as root by NEMESIS at boot, takes the car's button devices from Android only while a button is set, and gives Android an identical copy of each. Presses left on Default go to the copy untouched; the others it handles itself, including the stars.
- **CarPlay and Android Auto:** NEMESIS's LivePatch adds Button Mapper's calls to the car's CarPlay app (`com.daudio.app.dipo`) and Android Auto app at install, fitted to the car's own copies: the chosen screens, Siri and Assistant, Home and Back, the Play/Pause toggle, and when a session starts and ends.
- **Car app, Back, Home, Answer and Voice (Car), Seek, Tune and Preset:** the service opens the screen or sends the press as root, the way the car's home menu would.
- **HUD On/Off, HUD AR/Std, HUD Bright and HUD Dim:** the service asks the car's settings service (USM) as root, as above.
- **Launcher:** the app opens Android's home screen.
- **Climate, seats and Wheel Heat:** the service sends them to the car's climate (DATC) and settings (USM) services as root, as above.
- **Steering wheel volume:** the wheel's VOLUME UP/DOWN send the same volume key to Android as the head unit's knob, but their own scan codes; the service tells them apart by those, so only the wheel's can be set.
- **Profiles:** the app listens to the car's user profile service itself.
- **Settings** are kept by the service in a folder only root can read; the app reads and changes them through the service.

## Building

`gen5w-button-mapper/build.sh` builds both versions and all the release files into `gen5w-button-mapper/out/`: the HMG-API mod (the app, the hooks) and the NEMESIS-only package (`nemesis/build.sh`: its own app build, the root service, and the LivePatch changes, checked against the car's stock apps). It needs JDK 8 to 17, clang and lld, Android build-tools, an API 19 `android.jar`, HMG-API's mod SDK, NEMESIS's source (its porter), the car's stock CarPlay and Android Auto apps and framework, and your own signing keys; the variables are listed at the top of the script. A build signed with a different author key installs as a different author, so it can't update an install of the official release.

## Support

Gen5W Button Mapper is free. If it's useful to you, you can leave a tip to support DeFlight's work on it and future mods: **[PayPal](https://paypal.me/deflight)** (one-time, no account needed) or **[GitHub Sponsors](https://github.com/sponsors/DeFlight)** (one-time or monthly, with a GitHub account). Tips are optional and don't unlock anything.

[![Donate with PayPal](https://img.shields.io/badge/Donate-PayPal-0070BA?logo=paypal&logoColor=white)](https://paypal.me/deflight) [![Sponsor on GitHub](https://img.shields.io/badge/Sponsor-GitHub-EA4AAA?logo=githubsponsors&logoColor=white)](https://github.com/sponsors/DeFlight)

## Credits

- [Open-HMG/HMG-API](https://github.com/Open-HMG/HMG-API), the mod platform the HMG-API version runs on.
- [xwtk/hmg_nemesis](https://github.com/xwtk/hmg_nemesis), NEMESIS, which installs and runs the NEMESIS-only version.
- [JacobPantuso/ccnc-gen5w](https://github.com/JacobPantuso/ccnc-gen5w) (ccNC), whose climate code showed the values the car's climate screen sends. Button Mapper uses the same values with its own code.
- [samrum/HMG-Leafia-Plus](https://github.com/samrum/HMG-Leafia-Plus) found that the phone ignores the CarPlay Home button until the car lists Home and Back as buttons it has. Button Mapper implements that independently and contains no code from it.

## Disclaimer

Not affiliated with or endorsed by Apple, Hyundai, Kia or Genesis. CarPlay, Siri and iPhone are trademarks of Apple Inc. Spotify, Tidal, Audible, Pandora, Amazon Music, YouTube Music, Waze, Google Maps, WhatsApp and Claude are trademarks of their owners. Modifying your car's head unit is at your own risk.

## License

MIT, see [LICENSE](LICENSE).
