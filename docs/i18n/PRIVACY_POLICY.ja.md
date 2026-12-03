# ヴァーダントパルス (VerdantPulse) — プライバシーポリシー

**最終更新日:** 2026-12-03 · **Package ID:** `io.appfactory.verdantpulse`

> **言語:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | **日本語** | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 100% オフライン優先の植物管理
植物リスト、部屋、水やり記録、挿し木データ、207種以上の図鑑は Android Room と DataStore を通じて **100% 端末内に保存** されます。照度測定は端末の `TYPE_LIGHT` センサーをローカルでのみ使用し、送信や記録は行いません。

## 2. 広告ゼロ・トラッカーゼロ
ヴァーダントパルスには **広告 SDK**、**行動解析**、**サードパーティ追跡ライブラリ** が一切含まれていません。

## 3. オープンソース・オフラインモード (`foss` フレーバー)
オープンソース版 `foss`（F-Droid / IzzyOnDroid / GitHub Releases）は **`INTERNET` 権限を一切要求しません**。すべてのデータと JSON バックアップはローカルに留まります。

## 4. 任意のクラウド同期 (`play` フレーバー)
サインインは完全に任意です。Google Play 版で Google またはメールでサインインした場合のみ、暗号化セッションとバックアップが専用 Firestore (`verdant-pulse`) に保存され、**設定** からいつでも完全削除できます。

## 5. ローカル管理とデータポータビリティ
設定画面からいつでも JSON 書き出し・復元、キャッシュ削除、クラウドアカウント削除が可能です。

## 6. 情報提供に関する免責
本アプリの水やり周期や毒性情報は参考用です。ペットが葉を口にした場合は必ず獣医師にご相談ください。
