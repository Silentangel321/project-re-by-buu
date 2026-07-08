# BUU TOOL

BUU TOOL is a styled Android workspace and **safe reverse-engineering / inspector** project built for:

- **Package:** `com.honneybuu.tool`
- **App name:** `BUU TOOL`
- **Author / Team:** `HonneybuuModzDevelopmentTeam`
- **Stack:** Kotlin + Jetpack Compose
- **Default language:** English
- **Optional language:** German
- **Default colors:** Purple base + Green accents

## Final delivered files

This delivery now includes:

- `buuTool.apk`
- `source.zip`
- `readme.md`
- `soon.md`
- `project-re-by-buu.zip`

## Design and visual system

The app was styled with the requested direction:

- purple as the main base color
- green as the main accent color
- rounded corners
- softly pulsing purple borders
- gradient brand headers
- splash screen setup
- custom launcher icon setup
- dark / light mode toggle
- base color can be changed
- accent color can be changed
- theme presets can be:
  - saved
  - loaded
  - exported
  - imported from other people

## Language behavior

- app defaults to **English**
- user can switch to **Deutsch / German** in Settings

## Implemented feature overview

### 1. Dashboard
- branded header
- current status cards
- recent activity list
- quick overview for:
  - files
  - folders
  - APK analysis
  - nickname
  - favorites
  - jobs

### 2. Files workspace
- file picker
- folder picker
- multi-pane explorer cards
- nested folder navigation inside a pane
- per-pane back navigation
- file / folder details dialog
- sorting:
  - name
  - type
  - size
- text filter
- favorites
- history
- file history
- hidden-files toggle support
- compact explorer mode support
- text-style file preview for formats like:
  - txt
  - xml
  - json
  - smali
  - java
  - kt
  - properties
  - svg
  - html
  - md
- preview encodings:
  - Auto Detect
  - UTF-8
  - UTF-8-BOM
  - UTF-16LE
  - UTF-16BE

### 3. APK Inspector
- read-only APK analysis
- sections:
  - Summary
  - Components
  - Resources
  - Security
- inspector search
- APK metadata / package information
- manifest presence and size
- XML and assets counters
- DEX and ZIP structure counters
- resource / ARSC summary
- permissions list
- signer fingerprints
- native ABI list
- component overviews:
  - activities
  - services
  - receivers
  - providers
- report export as:
  - Markdown
  - JSON
  - TXT
  - HTML

### 4. Jobs & Logs
- queue
- progress bars
- completed jobs
- log list
- demo job controls

### 5. Settings / Theme / Sharing
- dark mode toggle
- light mode toggle
- editable base color
- editable accent color
- theme preset naming
- save preset locally
- export preset as JSON
- import preset from JSON
- load saved presets
- persistent settings storage

### 6. Signing Center
- load own keystore / key container files
- inspect alias count
- inspect certificate entries
- subject
- issuer
- valid from
- valid to
- signature algorithm
- SHA-1
- SHA-256

### 7. Utility tools
- nickname generator
- keyboard layout converter
- URL encoding helper
- string array builder
- hex color preview

## Build result

A successful Android debug build was completed in the sandbox and the APK was produced.

APK path used:
- `buu-tool/app/build/outputs/apk/debug/app-debug.apk`

Copied deliverable:
- `buuTool.apk`

## Packaging result

### `source.zip`
Contains the `buu-tool/` project source.

### `project-re-by-buu.zip`
Contains:
- `buuTool.apk`
- `source.zip`
- `readme.md`
- `soon.md`

## Scope note

This project was completed as a **safe reverse-engineering / analysis / workspace build**.
It focuses on:
- inspection
- read-only analysis
- reporting
- workspace tooling
- signing / certificate inspection for own key material

Items that were not implemented are listed in `soon.md`.
