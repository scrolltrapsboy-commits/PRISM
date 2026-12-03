---
name: "PRISM OS — White Liquid Glass"
description: "Minimalist White Liquid Glass design system for the PRISM OS smartwatch and PRISM Companion Android ecosystem."
---

## Overview

PRISM OS and PRISM Companion share a unified **White Liquid Glass** aesthetic engineered for clarity, calm precision, and hardware-grade elegance. Surfaces float like precision-ground optical glass over pure white and soft alabaster planes, using subtle translucency, fine light-catching borders, and generous whitespace rather than saturated colors or heavy shadows.

The visual language balances **Minimalism** with **Optical Glassmorphism**: near-black typography (`#171717`) anchors every reading surface, while translucent frosted layers, silver highlights, and muted semantic indicators communicate live watch telemetry without visual noise.

## Colors

The palette is strictly achromatic and light-first. Pure white (`#FFFFFF`) and soft white (`#FAFAFA`) form the primary canvas, with translucent glass panels layered above them. Color appears only for semantic states (muted green for connected/success, muted amber for caution/syncing, muted red for errors/alerts).

```yaml
colors:
  silver-accent: "#E5E5E7"
  glass-border: "#EAEAEB"
  success: "#2E6F4E"
  on-success: "#FFFFFF"
  success-container: "#EBF5EF"
  on-success-container: "#1B4730"
  warning: "#8C5E1A"
  on-warning: "#FFFFFF"
  warning-container: "#FAF2E6"
  on-warning-container: "#593A0D"
  light:
    primary: "#171717"
    on-primary: "#FFFFFF"
    primary-container: "#E5E5E7"
    on-primary-container: "#171717"
    secondary: "#5F5E5E"
    on-secondary: "#FFFFFF"
    secondary-container: "#F3F3F4"
    on-secondary-container: "#171717"
    tertiary: "#474746"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#EFEFF1"
    on-tertiary-container: "#171717"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FDECEC"
    on-error-container: "#7A1111"
    background: "#FFFFFF"
    on-background: "#171717"
    surface: "#FFFFFF"
    surface-dim: "#F0F0F2"
    surface-bright: "#FFFFFF"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#FAFAFA"
    surface-container: "#F5F5F7"
    surface-container-high: "#EFEFF1"
    surface-container-highest: "#E5E5E7"
    on-surface: "#171717"
    surface-variant: "#EFEFF1"
    on-surface-variant: "#666666"
    outline: "#888888"
    outline-variant: "#E5E5E7"
    inverse-surface: "#171717"
    inverse-on-surface: "#FFFFFF"
    inverse-primary: "#E5E5E7"
  dark:
    primary: "#F5F5F7"
    on-primary: "#171717"
    primary-container: "#2C2C2E"
    on-primary-container: "#F5F5F7"
    secondary: "#A1A1A6"
    on-secondary: "#171717"
    secondary-container: "#242426"
    on-secondary-container: "#E5E5E7"
    tertiary: "#8E8E93"
    on-tertiary: "#171717"
    tertiary-container: "#2C2C2E"
    on-tertiary-container: "#E5E5E7"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#5C1414"
    on-error-container: "#FFDAD6"
    background: "#121214"
    on-background: "#F5F5F7"
    surface: "#121214"
    surface-dim: "#0C0C0E"
    surface-bright: "#2C2C2E"
    surface-container-lowest: "#0C0C0E"
    surface-container-low: "#1A1A1C"
    surface-container: "#202023"
    surface-container-high: "#28282B"
    surface-container-highest: "#323236"
    on-surface: "#F5F5F7"
    surface-variant: "#2C2C2E"
    on-surface-variant: "#A1A1A6"
    outline: "#78787D"
    outline-variant: "#2C2C2E"
    inverse-surface: "#F5F5F7"
    inverse-on-surface: "#171717"
    inverse-primary: "#171717"
```

## Typography

**Wix Madefor Display** gives headings and watch-face numerals crisp geometric authority, paired with **Instrument Sans** for clean, legible interface copy and **Spline Sans Mono** for firmware versions, MAC addresses, and tabular telemetry.

```yaml
typography:
  display-lg:
    fontFamily: "Wix Madefor Display"
    fontSize: 40px
    fontWeight: 600
    lineHeight: 44px
    letterSpacing: -0.75px
  display-lg-mobile:
    fontFamily: "Wix Madefor Display"
    fontSize: 32px
    fontWeight: 600
    lineHeight: 36px
    letterSpacing: -0.5px
  headline-lg:
    fontFamily: "Wix Madefor Display"
    fontSize: 28px
    fontWeight: 600
    lineHeight: 34px
    letterSpacing: -0.4px
  headline-md:
    fontFamily: "Wix Madefor Display"
    fontSize: 22px
    fontWeight: 600
    lineHeight: 28px
    letterSpacing: -0.25px
  title-lg:
    fontFamily: "Instrument Sans"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: -0.1px
  title-md:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 18px
    letterSpacing: 0.1px
  label-md:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.2px
  label-sm:
    fontFamily: "Instrument Sans"
    fontSize: 11px
    fontWeight: 500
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
    fontSize: 11px
    fontWeight: 500
    lineHeight: 14px
    letterSpacing: 0.2px
```

## Layout & Spacing

PRISM Companion uses a single-column mobile fluid grid (`390px` base) with `20px` page margins and `12px`–`16px` vertical card gaps, leaving room for a floating translucent bottom navigation dock. PRISM OS smartwatch screens are framed inside a circular `280px`–`300px` bezel centered on a clean studio stage, keeping all interactive targets within circular safe insets.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 32px
  page-margin: 20px
```

## Elevation & Depth

Depth is achieved through **White Liquid Glass** layering rather than heavy drop shadows:
- Translucent white surfaces (`bg-light-surface-container-lowest/80` or `bg-light-surface-container-low/75`) with `backdrop-blur-xl`
- Crisp `1px` specular white-grey borders (`border-light-outline-variant/80`) and subtle inner top highlights (`shadow-[inset_0_1px_0_rgba(255,255,255,0.9),0_8px_24px_rgba(0,0,0,0.04)]`)
- Floating navigation bars and action pills sit one optical plane above scrolling content with `z-30` and soft ambient diffusion.

## Shapes

Generous, organic curvature defines the hardware-software continuity: cards use `24px` (`rounded-xl`) corners, compact tiles use `16px` (`rounded-lg`), controls and pills use `9999px` (`rounded-full`), and watch previews are strictly circular (`rounded-full overflow-hidden`).

```yaml
rounded:
  sm: 8px
  DEFAULT: 12px
  md: 16px
  lg: 20px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Motion feels fluid, weightless, and optical. Interactive glass buttons respond immediately (`120ms`), while glass sheets and watch-face transitions glide smoothly (`280ms`). Custom boot animations on the watch display support `transform`, `opacity`, and `filter: blur()` for realistic optical reveals.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-enter:
    duration: 280ms
    delay: 0ms
    timingFunction: cubic-bezier(0.16, 1, 0.3, 1)
  surface-exit:
    duration: 180ms
    delay: 0ms
    timingFunction: cubic-bezier(0.4, 0, 1, 1)
```

## Voice & Content Strategy

- **Tone:** Calm, precise, hardware-fluent. Avoid marketing fluff, exclamation marks, or generic Android prompts.
- **Capitalisation:** Sentence case for labels, settings, and helper text; concise Title Case for screen headers and watch-face names.
- **Numbers & Telemetry:** Always use `tabular-nums` for battery percentages, heart rate (`bpm`), steps, durations, and firmware versions (`WA37V1`).
- **Hardware Honesty:** Never claim unverified firmware capabilities (e.g., boot animation flashing or SpO2) are active until device verification succeeds.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Slider** → `@components/slider.html` — `slider-continuous`, `slider-discrete`, `slider-range`
- **Toggle** → `@components/toggle.html` — `toggle-standard`, `toggle-label`, `toggle-description`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
