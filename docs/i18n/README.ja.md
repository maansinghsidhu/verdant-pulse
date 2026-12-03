# ヴァーダントパルス (VerdantPulse)

**オフライン観葉植物ケア、ライブ照度計＆挿し木日誌 — 広告ゼロ・登録不要・100%オフライン対応。**

> **言語:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | **日本語** | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

ヴァーダントパルス (`io.appfactory.verdantpulse`) は、Kotlin、Jetpack Compose、Material 3、Room、DataStore、Jetpack Glance で構築されたオープンソースの Android アプリです。

---

## 主な機能

### 無料プラン（100%オフライン・広告なし）
- 無制限の観葉植物インベントリ管理
- 季節別蒸散水やりエンジン（南半球対応）
- `TYPE_LIGHT` センサーによるライブ Lux & FC 照度計
- ペット安全フィルター付き207種以上のオフライン図鑑カード
- 今日のキュー + Glance ウィジェット、クイックタイル＆ショートカット
- ローカル JSON バックアップ＆復元

### Pro 温室スタジオ
- 比較スライダー付き挿し木・成長スタジオ
- 冬期休眠自動停止付き NPK 肥料＆植え替えプランナー
- 部屋別微気候マトリックス
- 印刷用 PDF・PNG シッター向けお世話シート生成

---

## プライバシー＆フレーバー設計 (`foss` vs `play`)

- `foss`: F-Droid / IzzyOnDroid / GitHub Releases — 100% offline, zero `INTERNET` permission, zero Google Play Services / Firebase.
- `play`: Google Play — offline-first core with optional Google Sign-In / Email & Firestore sync (`verdant-pulse` named database).

---

## ソースからビルド

```bash
./gradlew testFossDebugUnitTest assembleFossDebug
./gradlew assembleFossRelease assemblePlayRelease
```

---

## ライセンス

[Apache License 2.0](../../LICENSE) に基づき公開されています。
