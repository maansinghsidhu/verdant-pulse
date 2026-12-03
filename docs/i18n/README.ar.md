# فيردانت بالس (VerdantPulse)

**إيقاع العناية بالنباتات المنزلية دون اتصال، مقياس اللوكس المباشر، وسجل الإكثار — بلا إعلانات، 100% دون اتصال.**

> **اللغات:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | **العربية**

فيردانت بالس (`io.appfactory.verdantpulse`) تطبيق أندرويد مفتوح المصدر مبني باستخدام Kotlin و Jetpack Compose و Material 3 و Room و DataStore و Jetpack Glance.

---

## المزايا الرئيسية

### المستوى المجاني (100% دون اتصال، بلا إعلانات)
- مخزون نباتات غير محدود
- محرك النتح الموسمي (مع دعم نصف الكرة الجنوبي)
- مقياس إضاءة مباشر (Lux و FC) عبر مستشعر `TYPE_LIGHT`
- أكثر من 207 بطاقة أنواع دون اتصال مع مرشحات الأمان للحيوانات
- قائمة اليوم + أداة Glance ومربع الإعداد السريع والاختصارات
- نسخ احتياطي واستعادة محلية بصيغة JSON

### استوديو المشتل Pro
- استوديو الإكثار والنمو مع شريط مقارنة تفاعلي
- مخطط التسميد NPK والنقل مع إيقاف تلقائي خلال السكون الشتوي
- مصفوفة المناخ الدقيق للغرف
- مولد بطاقات العناية القابلة للطباعة PDF و PNG

---

## الخصوصية وبنية الإصدارات (`foss` مقابل `play`)

- `foss`: F-Droid / IzzyOnDroid / GitHub Releases — 100% offline, zero `INTERNET` permission, zero Google Play Services / Firebase.
- `play`: Google Play — offline-first core with optional Google Sign-In / Email & Firestore sync (`verdant-pulse` named database).

---

## البناء من المصدر

```bash
./gradlew testFossDebugUnitTest assembleFossDebug
./gradlew assembleFossRelease assemblePlayRelease
```

---

## الترخيص

مرخص بموجب [Apache License 2.0](../../LICENSE).
