# YeşilNabız (VerdantPulse)

**Çevrimdışı ev bitkisi bakım ritmi, canlı lüks ölçer ve çoğaltma günlüğü — sıfır reklam, %100 çevrimdışı.**

> **Diller:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | **Türkçe** | [العربية](README.ar.md)

YeşilNabız (`io.appfactory.verdantpulse`), Kotlin, Jetpack Compose, Material 3, Room, DataStore ve Jetpack Glance ile geliştirilmiş açık kaynaklı bir Android bitki bakım uygulamasıdır.

---

## Temel Özellikler

### Ücretsiz Katman (%100 Çevrimdışı, Sıfır Reklam)
- Sınırsız bitki envanteri
- Mevsimsel evapotranspirasyon motoru (Güney Yarımküre destekli)
- `TYPE_LIGHT` sensörüyle canlı ortam Lux & FC ölçer
- Evcil hayvan dostu filtreli 207+ çevrimdışı tür kartı
- Bugünkü Bakım Sırası + Glance Widget, Hızlı Kare ve Kısayollar
- Yerel JSON yedekleme ve geri yükleme

### Pro Sera Stüdyosu
- Karşılaştırma kaydırıcılı Çoğaltma ve Büyüme Stüdyosu
- Otomatik kış uykusu duraklatmalı NPK gübre ve saksı planlayıcı
- Çok odalı mikroklima matrisi
- Yazdırılabilir PDF & PNG bitki bakıcısı rehberi oluşturucu

---

## Gizlilik ve Dağıtım Mimarisi (`foss` vs `play`)

- `foss`: F-Droid / IzzyOnDroid / GitHub Releases — 100% offline, zero `INTERNET` permission, zero Google Play Services / Firebase.
- `play`: Google Play — offline-first core with optional Google Sign-In / Email & Firestore sync (`verdant-pulse` named database).

---

## Kaynaktan Derleme

```bash
./gradlew testFossDebugUnitTest assembleFossDebug
./gradlew assembleFossRelease assemblePlayRelease
```

---

## Lisans

[Apache License 2.0](../../LICENSE) ile lisanslanmıştır.
