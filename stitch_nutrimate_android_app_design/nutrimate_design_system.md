---
name: "NutriMate Wellness System"
description: "Fresh, airy light-mode Android design system combining emerald nutrition tracking, sky-blue hydration cues, and warm food-marketplace photography for Indonesian university students."
---

## Overview

NutriMate is a smart healthy food and lifestyle companion built for Gen Z university students in Indonesia (SDGs 3 – Good Health and Well-Being). The interface blends soft, airy wellness minimalism with tactile, rounded Android Material-inspired cards and crisp food photography. Every screen prioritizes scannability between lectures: one clear focal metric per card, generous breathing room, and friendly Bahasa Indonesia copy.

## Colors

The palette adapts the four visual references into a cohesive light-mode wellness system:

- **Primary (Leaf Emerald):** Anchors nutrition progress rings, primary CTAs, and active navigation states.
- **Secondary (Hydration Sky):** Dedicated to water intake waves, hydration targets, and quick-add water controls.
- **Tertiary (Warm Tangerine):** Highlights food marketplace badges, star ratings, and calorie/macro accents.
- **Surfaces:** Crisp white cards (`surface-container-lowest`) layered over an ultra-soft mint-tinted canvas (`surface`) for effortless separation without heavy borders.

```yaml
colors:
  water-bright: "#2575FC"
  lime-glow: "#D9F99D"
  on-lime-glow: "#181D17"
  success: "#15803D"
  on-success: "#FFFFFF"
  warning: "#D97706"
  on-warning: "#2A2A2A"
  light:
    primary: "#00652C"
    on-primary: "#FFFFFF"
    primary-container: "#15803D"
    on-primary-container: "#D3FFD5"
    secondary: "#006398"
    on-secondary: "#FFFFFF"
    secondary-container: "#E0F2FE"
    on-secondary-container: "#00476E"
    tertiary: "#9A3500"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#FFEDE7"
    on-tertiary-container: "#7F2B00"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#F6FBF2"
    on-background: "#181D17"
    surface: "#F6FBF2"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F0F5EC"
    surface-container: "#EAEFE6"
    surface-container-high: "#E4EAE1"
    on-surface: "#181D17"
    surface-variant: "#DAE6D7"
    on-surface-variant: "#3F493F"
    outline: "#6F7A6E"
    outline-variant: "#BECABC"
    inverse-surface: "#2C322C"
    inverse-on-surface: "#EDF2E9"
  dark:
    primary: "#79DB8D"
    on-primary: "#003916"
    primary-container: "#15803D"
    on-primary-container: "#D3FFD5"
    secondary: "#93CCFF"
    on-secondary: "#003351"
    secondary-container: "#004B73"
    on-secondary-container: "#CCE5FF"
    tertiary: "#FFB599"
    on-tertiary: "#5A1C00"
    tertiary-container: "#7F2B00"
    on-tertiary-container: "#FFDBCE"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#0F1510"
    on-background: "#DFE4DB"
    surface: "#0F1510"
    surface-container-lowest: "#0A0F0A"
    surface-container-low: "#181D17"
    surface-container: "#1B211B"
    surface-container-high: "#262B26"
    on-surface: "#DFE4DB"
    surface-variant: "#3F493F"
    on-surface-variant: "#BECABC"
    outline: "#889487"
    outline-variant: "#3F493F"
    inverse-surface: "#DFE4DB"
    inverse-on-surface: "#2C322C"
```

## Typography

NutriMate pairs **Rubik** for friendly, approachable headlines and big numeric metrics with **Plus Jakarta Sans** for crisp Indonesian body copy and UI labels, plus **Red Hat Mono** for tabular nutrition/price figures where needed. Every screen uses `-mobile` variants for display and large headlines on 390px Android viewports.

```yaml
typography:
  display-lg:
    fontFamily: "Rubik"
    fontSize: 40px
    fontWeight: 700
    lineHeight: 46px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Rubik"
    fontSize: 32px
    fontWeight: 700
    lineHeight: 38px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Rubik"
    fontSize: 34px
    fontWeight: 600
    lineHeight: 40px
    letterSpacing: -0.25px
  headline-lg-mobile:
    fontFamily: "Rubik"
    fontSize: 24px
    fontWeight: 600
    lineHeight: 30px
    letterSpacing: -0.2px
  headline-md:
    fontFamily: "Rubik"
    fontSize: 20px
    fontWeight: 600
    lineHeight: 26px
    letterSpacing: 0px
  title-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  body-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  body-sm:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0.1px
  label-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 18px
    letterSpacing: 0.1px
  label-sm:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 11px
    fontWeight: 600
    lineHeight: 14px
    letterSpacing: 0.2px
  mono-md:
    fontFamily: "Red Hat Mono"
    fontSize: 13px
    fontWeight: 500
    lineHeight: 18px
    letterSpacing: 0px
```

## Layout & Spacing

Designed for a 390px Android portrait viewport with a 4px base grid and 16px horizontal page margins. Sibling elements inside cards and lists use `gap-*` utilities rather than child margins. Bottom navigation is fixed at the bottom (`z-30`) with matching `pb-24` clearance on `<main>`.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 24px
  page-margin: 16px
```

## Elevation & Depth

Hierarchy relies on tonal surface stepping (`surface` → `surface-container-lowest` white cards → `surface-container-low` inner chips) paired with subtle 1px `outline-variant` hairlines and soft ambient shadows (`shadow-sm`). Avoid heavy drop shadows or dark glassmorphism.

## Shapes

Friendly, generous pill and rounded-card geometry inspired by the Dribbble references: 20px–24px for primary cards, 16px for food thumbnails, and full pill (`9999px`) for filter chips, search inputs, and primary action buttons.

```yaml
rounded:
  sm: 8px
  DEFAULT: 12px
  md: 16px
  lg: 20px
  xl: 24px
  2xl: 28px
  full: 9999px
```

## Motion & Micro-interaction

Transitions are snappy and responsive for everyday mobile taps (`120ms` for button/chip states, `240ms` for sheet or panel transitions). Only animate `transform`, `opacity`, and colors.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 240ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
```

## Voice & Content Strategy

- **Language:** All visible UI copy is in natural, friendly **Bahasa Indonesia** tailored to Indonesian university students (e.g., *"Halo, Raka!"*, *"Sisa Kalori"*, *"Catat Sudah Dimakan"*, *"Tambah Air"*).
- **Capitalisation:** Sentence case for greetings and descriptions; Title Case for navigation labels and food menu names.
- **Formatting:** Indonesian currency uses `Rp15.000` (no space, dot thousands separator); calories use `520 kkal`; water uses `1.000 ml` or `250 ml`.
- **Action Labels:** Verb-first, outcome-clear labels (*"Catat Sudah Dimakan"*, *"Jelajahi Menu"*, *"Tambah +250 ml"*).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Searchbar** → `@components/searchbar.html` — `searchbar-standard`, `searchbar-with-suggestions`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
