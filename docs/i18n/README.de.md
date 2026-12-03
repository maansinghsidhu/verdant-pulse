# GrünPuls (VerdantPulse)

**Offline-Gießrhythmus für Zimmerpflanzen, Live-Luxmeter & Stecklingstagebuch — werbefrei, 100% offline.**

> **Sprachen:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | **Deutsch** | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

GrünPuls (`io.appfactory.verdantpulse`) ist ein Open-Source-Android-Begleiter auf Basis von Kotlin, Jetpack Compose, Material 3, Room, DataStore und Jetpack Glance.

---

## Hauptfunktionen

### Kostenlose Basis (100% Offline, Keine Werbung)
- Unbegrenztes Pflanzeninventar
- Saisonale Evapotranspirations-Engine (inkl. Südhalbkugel)
- Live-Umgebungslichtmesser (Lux & FC) über `TYPE_LIGHT`-Sensor
- 207+ Offline-Artenkarten mit Haustier-Sicherheitsfiltern
- Heutige Pflege + Glance-Widget, Quick Tile & App-Shortcuts
- Lokales JSON-Backup & Wiederherstellung

### Pro-Gewächshaus-Studio
- Vermehrungs- & Wachstumsstudio mit Vergleichsregler
- NPK-Dünge- & Umtopfplaner mit automatischer Winterruhe-Pause
- Raum-Mikroklima-Matrix
- Druckbarer PDF- & PNG-Pflegeblatt-Generator

---

## Datenschutz & Flavor-Architektur (`foss` vs `play`)

- `foss`: F-Droid / IzzyOnDroid / GitHub Releases — 100% offline, zero `INTERNET` permission, zero Google Play Services / Firebase.
- `play`: Google Play — offline-first core with optional Google Sign-In / Email & Firestore sync (`verdant-pulse` named database).

---

## Aus dem Quellcode bauen

```bash
./gradlew testFossDebugUnitTest assembleFossDebug
./gradlew assembleFossRelease assemblePlayRelease
```

---

## Lizenz

Lizenziert unter der [Apache License 2.0](../../LICENSE).
