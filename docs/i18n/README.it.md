# PolsoVerde (VerdantPulse)

**Ritmo di irrigazione offline, luxmetro dal vivo e diario di propagazione — zero pubblicità, 100% offline-first.**

> **Lingue:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | **Italiano** | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

PolsoVerde (`io.appfactory.verdantpulse`) è un compagno Android open source sviluppato con Kotlin, Jetpack Compose, Material 3, Room, DataStore e Jetpack Glance.

---

## Funzionalità principali

### Piano Gratis (100% Offline, Zero Pubblicità)
- Inventario illimitato di piante da interno
- Motore stagionale di evapotraspirazione (con emisfero australe)
- Luxmetro ambientale dal vivo (Lux e FC) con sensore `TYPE_LIGHT`
- 207+ schede specie offline con filtri pet-safe
- Coda di oggi + Widget Glance, riquadro rapido e scorciatoie
- Backup e ripristino JSON locale

### Studio Serra Pro
- Studio propagazione e crescita con cursore comparativo
- Pianificatore NPK e rinvasi con pausa invernale automatica
- Matrice microclima multi-stanza
- Generatore di schede stampabili PDF e PNG

---

## Privacy e architettura (`foss` vs `play`)

- `foss`: F-Droid / IzzyOnDroid / GitHub Releases — 100% offline, zero `INTERNET` permission, zero Google Play Services / Firebase.
- `play`: Google Play — offline-first core with optional Google Sign-In / Email & Firestore sync (`verdant-pulse` named database).

---

## Compilazione dai sorgenti

```bash
./gradlew testFossDebugUnitTest assembleFossDebug
./gradlew assembleFossRelease assemblePlayRelease
```

---

## Licenza

Distribuito sotto [Apache License 2.0](../../LICENSE).
