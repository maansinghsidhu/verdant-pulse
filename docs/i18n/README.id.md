# VerdantPulse

**Ritme perawatan tanaman hias offline, pengukur lux langsung & jurnal propagasi — tanpa iklan, 100% offline-first.**

> **Bahasa:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | **Bahasa Indonesia** | [Türkçe](README.tr.md) | [العربية](README.ar.md)

VerdantPulse (`io.appfactory.verdantpulse`) adalah aplikasi pendamping tanaman hias Android sumber terbuka yang dibangun dengan Kotlin, Jetpack Compose, Material 3, Room, DataStore, dan Jetpack Glance.

---

## Fitur Utama

### Paket Gratis (100% Offline, Tanpa Iklan)
- Inventaris tanaman tak terbatas
- Mesin evapotranspirasi musiman (dukungan Belahan Bumi Selatan)
- Pengukur cahaya sekitar langsung (Lux & FC) via sensor `TYPE_LIGHT`
- 207+ kartu spesies offline dengan filter aman hewan
- Antrean rawat hari ini + Widget Glance, Ubin Cepat & Pintasan
- Ekspor & pemulihan cadangan JSON lokal

### Studio Konservatori Pro
- Studio propagasi & pertumbuhan dengan penggeser perbandingan
- Perencana pupuk NPK & ganti pot dengan jeda dormansi musim dingin otomatis
- Matriks mikroklimat multi-ruang
- Generator lembar panduan PDF & PNG siap cetak

---

## Arsitektur Privasi & Flavor (`foss` vs `play`)

- `foss`: F-Droid / IzzyOnDroid / GitHub Releases — 100% offline, zero `INTERNET` permission, zero Google Play Services / Firebase.
- `play`: Google Play — offline-first core with optional Google Sign-In / Email & Firestore sync (`verdant-pulse` named database).

---

## Bangun dari Sumber

```bash
./gradlew testFossDebugUnitTest assembleFossDebug
./gradlew assembleFossRelease assemblePlayRelease
```

---

## Lisensi

Dilisensikan di bawah [Apache License 2.0](../../LICENSE).
