# हरितपल्स (VerdantPulse)

**ऑफ़लाइन पौधा देखभाल, लाइव लक्स लाइट मीटर और प्रवर्धन जर्नल — शून्य विज्ञापन, 100% ऑफ़लाइन।**

> **भाषाएँ:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | **हिन्दी** | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

हरितपल्स (`io.appfactory.verdantpulse`) Kotlin, Jetpack Compose, Material 3, Room, DataStore और Jetpack Glance से बना एक ओपन-सोर्स Android ऐप है।

---

## मुख्य विशेषताएँ

### मुफ़्त स्तर (100% ऑफ़लाइन, शून्य विज्ञापन)
- असीमित इनडोर पौधा सूची
- मौसमी वाष्पोत्सर्जन इंजन (दक्षिणी गोलार्ध सहित)
- `TYPE_LIGHT` सेंसर आधारित लाइव Lux और FC प्रकाश मीटर
- पालतू-सुरक्षित फ़िल्टर सहित 207+ ऑफ़लाइन प्रजाति कार्ड
- आज की कतार + Glance विजेट, क्विक टाइल और शॉर्टकट
- स्थानीय JSON बैकअप और पुनर्स्थापना

### Pro कंजर्वेटरी स्टूडियो
- तुलना स्लाइडर के साथ प्रवर्धन और वृद्धि स्टूडियो
- शीतकालीन विराम के साथ स्मार्ट NPK खाद और रीपॉटिंग प्लानर
- मल्टी-रूम माइक्रोक्लाइमेट मैट्रिक्स
- प्रिंट करने योग्य PDF और PNG देखभाल पत्रक जनरेटर

---

## गोपनीयता और फ़्लेवर संरचना (`foss` vs `play`)

- `foss`: F-Droid / IzzyOnDroid / GitHub Releases — 100% offline, zero `INTERNET` permission, zero Google Play Services / Firebase.
- `play`: Google Play — offline-first core with optional Google Sign-In / Email & Firestore sync (`verdant-pulse` named database).

---

## स्रोत से बिल्ड करें

```bash
./gradlew testFossDebugUnitTest assembleFossDebug
./gradlew assembleFossRelease assemblePlayRelease
```

---

## लाइसेंस

[Apache License 2.0](../../LICENSE) के अंतर्गत लाइसेंस प्राप्त।
