# SOON / NOT INCLUDED / NOT PLANNED

This file contains:
1. features that are still not implemented yet
2. features that are intentionally not included

## A. Not implemented yet, but still reasonable later

### Reverse-engineering viewers / inspectors
- dedicated hex viewer screen
- dedicated smali / code viewer with line numbers
- deeper XML viewer / decoder refinement
- deeper XML string-pool viewer
- deeper ARSC / resource detail browser
- richer resource querier UI
- file-type-based action sheets across the explorer
- larger certificate / signing workflow management
- richer report formatting and sharing polish
- broader app-wide translation coverage for every label
- more advanced large-file preview behavior
- stronger fast-scroll integration for long lists

### Build / signing / workspace
- release APK build flow
- richer keystore profile management
- stronger theme-preset library management
- more advanced import/export validation for theme files

## B. Intentionally not included here

These are not being added in this delivery:
- kill signature verification
- inject document provider into foreign APKs
- inject logging into foreign APKs
- bypass / anti-protection / anti-obfuscation features for foreign apps
- dex string decryption for third-party manipulation
- foreign private-key reuse / signature identity takeover
- manipulation features aimed at breaking integrity checks in third-party APKs

## C. Reason

The delivered project is intentionally kept within a **safe reverse-engineering / inspector / workspace** scope:
- read-only analysis
- workspace tools
- report export
- certificate inspection for own key material
- theme sharing
- UI customization
