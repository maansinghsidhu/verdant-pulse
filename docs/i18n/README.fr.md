# PoulsVert (VerdantPulse)

**Suivi d'arrosage hors ligne, luxmètre en direct et journal de bouturage — zéro pub, zéro abonnement imposé, 100% hors ligne.**

> **Langues:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | **Français** | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

PoulsVert (`io.appfactory.verdantpulse`) est un compagnon Android open source conçu avec Kotlin, Jetpack Compose, Material 3, Room, DataStore et Jetpack Glance.

---

## Fonctionnalités clés

### Offre Gratuite (100% Hors Ligne, Zéro Pub)
- Inventaire illimité de plantes d'intérieur
- Moteur saisonnier d'évapotranspiration (hémisphères nord et sud)
- Luxmètre ambiant en direct (Lux & FC) via capteur `TYPE_LIGHT`
- 207+ fiches d'espèces hors ligne avec filtres animaux
- File du jour + Widget Glance, tuile rapide et raccourcis
- Sauvegarde et restauration JSON locale

### Studio Serre Pro
- Studio de bouturage et croissance avec curseur comparatif
- Planificateur NPK et rempotage avec pause hivernale automatique
- Matrice de microclimat multi-pièces
- Générateur de fiches PDF et PNG imprimables

---

## Confidentialité & architecture (`foss` vs `play`)

- `foss`: F-Droid / IzzyOnDroid / GitHub Releases — 100% offline, zero `INTERNET` permission, zero Google Play Services / Firebase.
- `play`: Google Play — offline-first core with optional Google Sign-In / Email & Firestore sync (`verdant-pulse` named database).

---

## Compiler depuis les sources

```bash
./gradlew testFossDebugUnitTest assembleFossDebug
./gradlew assembleFossRelease assemblePlayRelease
```

---

## Licence

Sous licence [Apache License 2.0](../../LICENSE).
