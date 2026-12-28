---
name: "Kord"
description: "Minimalist warm-paper design system for Kord, a multi-device Bluetooth audio sharing Android app supporting up to four simultaneous listeners."
---

## Overview

Kord is a minimalist Android audio-sharing app designed for small groups—friends, study partners, or commuters—who want to listen to the same music together on their own Bluetooth headphones or speakers (up to 4 connected peers). The interface feels like a quiet, tactile piece of studio hardware on warm paper: calm, uncluttered, and immediately legible at a glance. Every surface prioritizes direct control over connected peers (individual volume, mute, audio sync offset, and connection status) without visual noise or decorative chrome.

## Colors

The palette pairs a warm paper neutral ground (`#FBF9F6`) with a grounded burnt sienna primary (`#781F00` / `#9A3412`) and an amber accent (`#D97706`) reserved for active playback and live sync states.

- **Primary:** Anchors play/pause controls, active sliders, and primary actions.
- **Secondary & Accent:** Highlights live Bluetooth peer badges and active sync indicators.
- **Neutral Surfaces:** Warm off-white tiers separate the now-playing card from individual peer control strips without heavy borders.

```yaml
colors:
  accent: "#D97706"
  success: "#15803D"
  warning: "#B45309"
  light:
    primary: "#781F00"
    on-primary: "#FFFFFF"
    primary-container: "#9A3412"
    on-primary-container: "#FFBDA9"
    secondary: "#904D00"
    on-secondary: "#FFFFFF"
    secondary-container: "#FE932C"
    on-secondary-container: "#663500"
    tertiary: "#004172"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#005999"
    on-tertiary-container: "#ABCFFF"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#FBF9F6"
    on-background: "#1B1C1A"
    surface: "#FBF9F6"
    surface-dim: "#DBDAD7"
    surface-bright: "#FBF9F6"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F5F3F0"
    surface-container: "#EFEEEB"
    surface-container-high: "#EAE8E5"
    surface-container-highest: "#E4E2DF"
    on-surface: "#1B1C1A"
    surface-variant: "#FCDCD3"
    on-surface-variant: "#57423C"
    outline: "#8B716A"
    outline-variant: "#DEC0B7"
    inverse-surface: "#30312F"
    inverse-on-surface: "#F2F0ED"
    inverse-primary: "#FFB59F"
  dark:
    primary: "#FFB59F"
    on-primary: "#5F1600"
    primary-container: "#9A3412"
    on-primary-container: "#FFBDA9"
    secondary: "#FFB77D"
    on-secondary: "#4D2600"
    secondary-container: "#D97707"
    on-secondary-container: "#3C1C00"
    tertiary: "#A0CAFF"
    on-tertiary: "#003259"
    tertiary-container: "#005999"
    on-tertiary-container: "#ABCFFF"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#131412"
    on-background: "#E4E2DF"
    surface: "#131412"
    surface-dim: "#131412"
    surface-bright: "#393938"
    surface-container-lowest: "#0E0E0D"
    surface-container-low: "#1B1C1A"
    surface-container: "#1F201E"
    surface-container-high: "#2A2A28"
    surface-container-highest: "#343533"
    on-surface: "#E4E2DF"
    surface-variant: "#57423C"
    on-surface-variant: "#DEC0B7"
    outline: "#A68B83"
    outline-variant: "#57423C"
    inverse-surface: "#E4E2DF"
    inverse-on-surface: "#30312F"
    inverse-primary: "#A53C19"
```

## Typography

Kord uses **Plus Jakarta Sans** for crisp, geometric titles and track headings, **Instrument Sans** for clean device labels and body text, and **Spline Sans Mono** for tabular timestamps, battery percentages, and millisecond sync offsets (`+20 ms`).

```yaml
typography:
  display-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 36px
    fontWeight: 700
    lineHeight: 42px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 24px
    fontWeight: 700
    lineHeight: 30px
    letterSpacing: -0.25px
  headline-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 20px
    fontWeight: 600
    lineHeight: 26px
    letterSpacing: -0.15px
  title-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  body-md:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  body-sm:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0.1px
  label-lg:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 18px
    letterSpacing: 0.1px
  label-sm:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 14px
    letterSpacing: 0.3px
  mono-md:
    fontFamily: "Spline Sans Mono"
    fontSize: 13px
    fontWeight: 500
    lineHeight: 18px
    letterSpacing: 0px
  mono-sm:
    fontFamily: "Spline Sans Mono"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 14px
    letterSpacing: 0px
```

## Layout & Spacing

The Android mobile layout (`390px` viewport) uses a single-column **Fluid Grid** with `16px` horizontal page margins and a `12px` vertical rhythm so up to 4 connected peer cards remain scannable without visual crowding. Inside cards, `12px` and `16px` padding keeps controls comfortable for thumb reach (`44px` minimum touch targets).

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

Kord relies on **Tonal layers** and **Low-contrast outlines** rather than heavy drop shadows. The main screen sits on `surface` (`#FBF9F6`), primary cards rest on `surface-container-lowest` (`#FFFFFF`) with a `1px` `outline-variant` hairline border, and inactive or secondary slots use `surface-container-low` (`#F5F3F0`). Interactive floating sheets or primary play buttons may use a subtle, diffused warm shadow.

## Shapes

Precision rounded corners give the app an approachable yet disciplined hardware feel: `12px` (`md`) for device and player cards, `8px` (`DEFAULT`) for compact action buttons, and `9999px` (`full`) for status pills, volume sliders, and circular playback buttons.

```yaml
rounded:
  sm: 4px
  DEFAULT: 8px
  md: 12px
  lg: 16px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Motion is crisp and immediate, matching audio hardware responsiveness. Volume and mute toggles react within `100ms`, while expanding a peer's sync-offset drawer decelerates smoothly over `200ms`. Nothing loops or pulses decoratively.

```yaml
motion:
  state-change:
    duration: 100ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 200ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 150ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

Copy is direct, concise, and free of marketing fluff.
- **Tone:** Calm, clear, and technical-friendly.
- **Capitalisation:** Sentence case for headings, device statuses, and buttons.
- **Terminology:** Always use "Peers" or "Connected devices" (up to 4 slots), "Sync offset" in `ms` (`+0 ms`, `-15 ms`), and "Pair device" / "Disconnect" for Bluetooth actions.
- **Numbers:** Timestamps (`02:14 / 04:38`), percentages (`75%`), and latency offsets (`+15 ms`) always use `tabular-nums` in `Spline Sans Mono`.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Slider** → `@components/slider.html` — `slider-continuous`, `slider-discrete`, `slider-range`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
