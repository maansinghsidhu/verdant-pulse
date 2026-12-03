# PulsoVerde (VerdantPulse)

**Ritmo de cuidados com plantas offline, luxímetro ao vivo e diário de propagação — sem anúncios, sem assinaturas obrigatórias, 100% offline.**

> **Idiomas:** [English](../../README.md) | [Español](README.es.md) | **Português (Brasil)** | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

PulsoVerde (`io.appfactory.verdantpulse`) é um aplicativo Android de código aberto feito com Kotlin, Jetpack Compose, Material 3, Room, DataStore e Jetpack Glance.

---

## Principais recursos

### Plano Grátis (100% Offline, Zero Anúncios)
- Inventário ilimitado de plantas
- Motor sazonal de evapotranspiração (com Hemisfério Sul)
- Luxímetro ambiente ao vivo (Lux e FC) via sensor `TYPE_LIGHT`
- 207+ fichas de espécies offline com filtros para pets
- Fila de hoje + Widget Glance, bloco rápido e atalhos
- Backup e restauração local em JSON

### Estúdio Conservatório Pro
- Estúdio de propagação e crescimento com comparador deslizante
- Planejador NPK e replantio com pausa automática no inverno
- Matriz de microclima por cômodo
- Gerador de guias imprimíveis em PDF e PNG

---

## Privacidade e variantes (`foss` vs `play`)

- `foss`: F-Droid / IzzyOnDroid / GitHub Releases — 100% offline, zero `INTERNET` permission, zero Google Play Services / Firebase.
- `play`: Google Play — offline-first core with optional Google Sign-In / Email & Firestore sync (`verdant-pulse` named database).

---

## Compilar a partir do código

```bash
./gradlew testFossDebugUnitTest assembleFossDebug
./gradlew assembleFossRelease assemblePlayRelease
```

---

## Licença

Licenciado sob a [Apache License 2.0](../../LICENSE).
