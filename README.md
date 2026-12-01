# ASCEND — Dele's personal System launcher

A home-screen launcher for the Poco X7 (HyperOS / Android 14+), in a sci‑fi "System window" style.
Once set as the default Home app it takes over the home screen, starts automatically after every
reboot, and the Home button or gesture always returns to it.

## New in v11 — Phone styles
- **Phone style** (Settings › Look): one tap for a whole look, each in light and dark —
  **iPhone** (square weather + calendar widgets, bigger squircle icons, frosted dock, Search pill, pull down to search),
  **Galaxy** (big easy-reach clock, rounded cards), **Pixel** (At a Glance, round icons, search bar under the dock),
  **Honor Magic** (Magic Capsule live status, centred thin clock) and **Xiaomi Hyper** (bold stacked clock), plus ASCEND's own Command centre.
- 10 new themes in the "Phone styles" group.
- The Command-centre bottom bar now shows on the home page only; other pages keep the page dots and Search.
- **Wallpapers from the Themes app now show**: when you apply a wallpaper in the Themes / Wallpaper app (or Built-in wallpapers), ASCEND switches to your phone wallpaper with only a light shade over it.
- Settings is now solid: taps can no longer reach apps behind it.
- New options: pull-down action (notifications or search) and hide app names under icons.
- Updates are published to github.com/efunnuga-bamidele/ascend-launcher-releases; ASCEND shows "Update available" when a new one is out.

## New in v10 — Command Centre
- New **Command centre** home layout (Settings › Home): ASCEND header, big clock, glass weather card, status tiles (battery, second city, work shift, focus), search with voice, six hubs (AI Workspace, Engineering, Field Operations, Cognitive Focus, Finance, Command Centre), Today + world clock, savings goal and week calendar, bottom bar.
- **ASCEND Glass** themes: Midnight Glass, Pro Gold and Arctic Glass.
- **Side sliders**: swipe in from the right edge for tools, split screen and favourites; from the left for controls (internet, Bluetooth, brightness, volume, torch, screenshot, lock and more).
- **Split screen**: app menu › "Split screen with…", saved pairs, or an app beside an engineering tool.
- **Edge panel over other apps**: a slim handle on the right edge of every app with dock apps and tools, opening full, split or floating.
- **Engineering tools** (built in, also in their own window): steam tables (IAPWS-IF97), boiler output & fuel, steam pipe sizing, flash steam, TDS blowdown, unit converter, electrical, pumps & water heat.

## New in v9 — Dusk
- New default **Dusk** theme with "Silk" artwork, original app icons in a squircle shape and calmer, rounder cards.
- Named page dots, a cleaner search pill and dock, a Settings button on the home screen, folders with a 3 x 3 preview.
- Layouts adapt to large text; better screen-reader labels. Applied once on update; change anything in Settings › Look.

## New in v8
- **Next alarm fixed**: only alarms from your Clock app are shown (other apps' reminders appear as a small note), with "Tomorrow · in 8 h" style wording. It updates as soon as you change an alarm.
- **Bigger second clock** showing the time difference (e.g. "+1 h").
- New widgets: **Quick controls** (torch, internet, Bluetooth, volume, Do Not Disturb, battery, location, camera, lock), **Work shift log** (start/end shift, hours today and this week, break reminders) and **Quick note**.

## New in v7
- Fixed Fade/Zoom transitions; type "settings" in Search to open ASCEND settings.

## New in v6
- **Double-tap to lock fixed** (v5 closed the permission screen instantly). Two ways to allow it: the Accessibility switch (keeps fingerprint unlock) or the screen-lock permission.
- **Drag and drop the home screen**: hold any widget or an empty spot, then drag cards up or down. The app row is now a card too and sits after the first widgets.
- App menu: **Add to / Remove from home screen**. Pull down on the home screen to open notifications.
- **Poco / HyperOS**: match ASCEND's colours to your phone wallpaper (optionally automatically), use the phone wallpaper as background, pick built-in wallpapers where the phone allows it, use your Poco theme icons where the phone allows it, and open the Themes app.

## New in v5
- **Arrange apps your way**: hold an app and drag it, on the home row, dock, loadouts and inside folders. Hold and let go for the app menu.
- **Rename folders**: open a folder and tap ✎ Rename.
- **Full settings screen** with tabs: Look, Icons, Wallpaper, Widgets, Lock, Home, About.
- **47 themes** in four groups: Professional, Code editors (Dracula, One Dark, Monokai, Nord, Solarized, GitHub, Tokyo Night, Gruvbox, Catppuccin, VS Code), Anime style and Sci-fi, plus a theme made from your own wallpaper.
- **9 icon styles x 6 shapes**, icon size and spacing sliders, and support for Play Store icon packs.
- **8 font styles** and **5 page transitions** (slide, depth, fade, cube, zoom).
- **Wallpapers**: download new ones, links to wallpaper sites, 8 artwork designs, and set the phone's own home / lock-screen wallpaper.
- **New widgets**: Clock & alarms, a tidier Weather widget, Heads-up alerts (ice, wind, rain, UV, battery, storage, next event, offline) and Navigate (travel mode, saved places, recent trips, nearby).
- **Lock options**: 6 cover-screen styles, double-tap to lock, Lock now, and shortcuts to the phone's own lock-screen settings. Widgets can be reordered.

## New in v4
- Tasks can be removed (✕), and finished ones cleared.
- **Time & weather follow your location** (town level, after you allow it): feels-like, rain chance, wind,
  humidity, UV, sunrise/sunset and the next six hours. Tap the second clock to change its city.
- **News headlines** widget (BBC feeds: Top stories, World, Africa, UK, Business, Technology).
- **Icon size**: Small (five per row), Medium, Large, Extra large.
- **20 themes**, each with its own built-in wallpaper artwork (Orbs, Bands, Rings, Dunes).
- **Cover screen**: a lock-screen style face shown after the screen was off (Clock & weather, Level & day, Focus).
- Greeting header, and "Search the web" from the search page.

## New in v3
- **Your own folders**: Folders page → "+ New folder", then tick the apps. A **Google** folder is made automatically.
- **Widget-first home screen**: world clock + hourly weather, agenda (your calendar), today's tasks, focus timer,
  travel (saved places, one-tap navigation), level & XP, phone status. Maps is always first in the app row.
- **Workshop page** for development: My Builds, Dev Tools, AI Tools.
- **14 themes**: 8 professional (clean cards, normal font) and 6 sci-fi.
- **6 icon styles** (Gloss, Colour, Aurora, Glass, Outline, Original) and 3 shapes.
- **Wallpaper**: pick your own images (one per page, or a slideshow), or change the phone wallpaper.

## New in v2
- **10 switchable themes** (THEMES chip → Control Panel). Add your own in `ui/Theme.kt`.
- **Glossy themed icons** in each theme's colours (can be switched back to original icons)
- **Dock** (up to 5 apps), **folders**, page dots and a search pill
- **World clock** (London / Lagos) and **weather** widget (town set in `Weather.kt`)
- Your wallpaper shows through (can be hidden)

## What it does (v1)
- **Status window**: player name, level, rank (E → S), XP bar, daily streak, a daily directive
- **Daily Quest**: 4 personal-growth quests a day; tap to complete for XP, clear all four for a +50 bonus
- **Work / Home modes**: auto (weekdays 07:00–17:59 = WORK) or tap the MODE chip to force one
- **Loadout**: the apps for the current mode; long-press any app to pin it to WORK or HOME
- **Inventory** (swipe left): every app, smart search (`wa` → WhatsApp, `gm` → Google Maps, Enter opens the top hit)
- **Auto groups**: WORK, LEARN, SOCIAL, TOOLS, FUN, OTHER; long-press to move an app
- **In-app updates**: shows a banner when a newer build is on GitHub Releases

## One-time setup
1. **Add two repository secrets** (GitHub → repo → Settings → Secrets and variables → Actions → New secret):
   - `KEYSTORE_BASE64`: the contents of `KEYSTORE_BASE64.txt`
   - `KEYSTORE_PASSWORD`: the contents of `KEYSTORE_PASSWORD.txt`

   Keep `ascend.jks` and its password somewhere safe (e.g. a password manager). Every update must be
   signed with this same key, or Android will refuse to install it over the old one.
2. Go to **Actions** → *Build & Release ASCEND* → **Run workflow** (or just push a change).
3. On the phone, open **Releases**, download `ascend-v1.0.N.apk` and install it (allow "install unknown apps" for your browser).
4. Open ASCEND and tap **HOME AUTHORITY NOT GRANTED**, then choose ASCEND as the default Home app.
   (Manual route on HyperOS: Settings → Apps → Default apps → Home app → ASCEND.)

### HyperOS tips so it never gets closed
- Settings → Apps → ASCEND → **Autostart: on**, and **Battery saver: No restrictions**
- In Recents, long-press ASCEND → **Lock**

## Upgrading it gradually
Edit the code (Android Studio, or straight on github.com), commit to `main`, and GitHub builds a new release.
The phone shows **UPDATE AVAILABLE** and you tap to install.

Easy first edits:
- `app/src/main/java/com/dele/ascend/Progress.kt`: your quests, XP values and daily directives
- `app/src/main/java/com/dele/ascend/Apps.kt`: keywords that decide which group an app lands in
- `app/src/main/java/com/dele/ascend/ui/Components.kt`: the colour palette (`Sys`)

## Limits (Android rules, not bugs)
A launcher replaces the home screen, app drawer and Home button. It can't replace the lock screen,
notification shade, quick settings or the Settings app without rooting the phone, which would put
banking apps and the warranty at risk.

## Build locally
`./gradlew assembleRelease` (JDK 17 + Android SDK 34). Without the signing env vars it uses the debug key.
