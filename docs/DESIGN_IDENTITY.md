# BrineVault — Design Identity & Craft Spec

## 1. Archetype & Brand Mood
- **Archetype:** **Organic Calm** — warm botanical fermentation pantry meets precision culinary lab.
- **Mood:** Grounded, breathable, tactile stoneware & clear glass jar aesthetic with high-legibility laboratory telemetry (`tnum` tabular monospace metrics). Zero cluttered dashboards or generic purple Material defaults.
- **UX Navigation Paradigm:** **Jar-Card Grid & Milestone Rail**
  - Custom top bar with `statusBarsPadding()`, active batch pill, Pro/Vault status chip, and quick settings/export trigger.
  - Horizontal **Milestone Rail** (`All Jars`, `Active Burp`, `Tapering`, `Aging / Ready`, `Safety Alert`) for instant fermentation lifecycle filtering.
  - Clean 4-destination bottom navigation (`Jars`, `Calculator`, `AI Check`, `Vault`) with adaptive rail support on wider screens.

## 2. Verified Light & Dark Color Palette (`>= 4.5:1` WCAG AA Contrast)
### Light Theme (Daylight Pantry)
- **Surface / Background:** `#F5F8F2` (Soft Cabbage-Leaf Cream)
- **Surface Container:** `#EBF1E6` · **Surface Container High:** `#E0E9D8`
- **OnSurface:** `#141D17` (14.2:1 contrast on `#F5F8F2`)
- **OnSurfaceVariant:** `#445348` (6.8:1 contrast on `#F5F8F2`)
- **Primary Accent:** `#2E6F40` (Brine Leaf Green, 5.9:1 with `#FFFFFF` OnPrimary)
- **Primary Container:** `#D0ECD5` / OnPrimaryContainer `#0B3919`
- **Secondary Accent:** `#B84A24` (Kimchi Gochugaru Terracotta, 5.1:1 with `#FFFFFF` OnSecondary)
- **Secondary Container:** `#FADAD0` / OnSecondaryContainer `#4A1707`
- **Tertiary Accent:** `#6B5B1E` (Amber Scoby Honey, 6.4:1 with `#FFFFFF`)
- **Error:** `#B3261E` · **Outline:** `#748377`

### Dark Theme (Cellar Night)
- **Surface / Background:** `#101512` (Deep Cellar Slate-Moss)
- **Surface Container:** `#18201B` · **Surface Container High:** `#222B25`
- **OnSurface:** `#E4ECE5` (14.4:1 contrast on `#101512`)
- **OnSurfaceVariant:** `#B8C7BA` (9.6:1 contrast on `#101512`)
- **Primary Accent:** `#80D496` / OnPrimary `#063918` (9.1:1 contrast)
- **Primary Container:** `#145229` / OnPrimaryContainer `#C7F2D0`
- **Secondary Accent:** `#F38C68` / OnSecondary `#4E1705` (7.0:1 contrast)
- **Secondary Container:** `#7D2B10` / OnSecondaryContainer `#FFDAD0`
- **Tertiary Accent:** `#DEC676` / OnTertiary `#3A3006`
- **Error:** `#F2B8B5` · **Outline:** `#8A998D`

- **Dynamic Color Policy:** Material You dynamic color is available as an optional toggle in Vault Settings (`useDynamicColor`, default `false`) so BrineVault's signature Organic Calm palette defines the first-run experience.

## 3. Typography & Tabular Numerals
- **Display & Headings:** `Outfit` (`res/font/outfit_variable.ttf`) — friendly geometric warmth with crisp stroke terminals.
- **Numeric Telemetry & Lab Readouts:** `JetBrains Mono` (`res/font/jetbrains_mono_variable.ttf`) with `fontFeatureSettings = "tnum"` on every salinity `%`, salt gram weight, pH value, day count, and burp countdown.
- **Font Scaling:** Tested up to `150%` (`fontScale = 1.5f`) using fluid `FlowRow` chips, non-truncated action labels, and scrollable containers.

## 4. Signature Interactive Canvas & Micro-Interactions
- **Interactive Jar-Fill & pH Acidification Curve Canvas (`JarAcidificationCanvas`):**
  - Renders a tactile cross-section vessel fill showing brine/mash ratio, rising CO2 micro-bubbles scaled by current fermentation day, and an interactive touch-scrubbable dual chart:
    1. **pH Acidification Curve** plotted against the mandatory `< 4.6 pH` FDA food-safety threshold band and `< 4.2 pH` shelf-stable zone.
    2. **Daily CO2 Activity Taper Bars** across Days 1–21 showing active burp frequency tapering into steady aging.
  - Haptic feedback (`HapticFeedbackType.TextHandleMove`) while scrubbing across days and `HapticFeedbackType.LongPress` when logging a burp or pH check.

## 5. Native Android Superpower
- **Jetpack Glance Jar-Burp & Day-Count Widget (`BrineVaultGlanceWidget`)** displaying the next-due ferment jar's Day count, salinity %, latest pH, and a 1-tap **Burp Done** widget button.
- **Actionable Burp-Done Notification (`BurpReminderWorker` + `BurpNotificationActionReceiver`)** allowing users to log gas release and schedule the next adaptive interval directly from the notification shade without opening the app.
- **Static App Shortcuts (`shortcuts.xml`)** for instant **New Ferment Jar** and **Brine Calculator** launch.
