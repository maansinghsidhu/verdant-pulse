# PulsoVerde (VerdantPulse)

**Ritmo de cuidado de plantas sin conexión, luxómetro en vivo y diario de propagación — cero anuncios, cero suscripciones forzadas, 100% offline.**

> **Idiomas:** [English](../../README.md) | **Español** | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

PulsoVerde (`io.appfactory.verdantpulse`) es una app Android de código abierto construida con Kotlin, Jetpack Compose, Material 3, Room, DataStore y Jetpack Glance.

---

## Características principales

### Nivel Gratis (100% Offline, Cero Anuncios)
- Inventario ilimitado de plantas
- Motor estacional de evapotranspiración (con hemisferio sur)
- Luxómetro ambiental en vivo (Lux y FC) con sensor `TYPE_LIGHT`
- 207+ fichas de especies sin conexión con filtros para mascotas
- Lista de hoy + Widget Glance, ajuste rápido y accesos directos
- Copia de seguridad y restauración JSON local

### Estudio Invernadero Pro
- Estudio de propagación y crecimiento con comparador deslizante
- Planificador NPK y trasplantes con pausa invernal automática
- Matriz de microclima multi-habitación
- Generador imprimible PDF y PNG para cuidadores

---

## Privacidad y sabores (`foss` vs `play`)

- `foss`: F-Droid / IzzyOnDroid / GitHub Releases — 100% offline, zero `INTERNET` permission, zero Google Play Services / Firebase.
- `play`: Google Play — offline-first core with optional Google Sign-In / Email & Firestore sync (`verdant-pulse` named database).

---

## Compilar desde el código fuente

```bash
./gradlew testFossDebugUnitTest assembleFossDebug
./gradlew assembleFossRelease assemblePlayRelease
```

---

## Licencia

Licenciado bajo [Apache License 2.0](../../LICENSE).
