# 버던트펄스 (VerdantPulse) — 개인정보 처리방침

**최종 업데이트:** 2026-12-03 · **Package ID:** `io.appfactory.verdantpulse`

> **언어:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | **한국어** | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 100% 오프라인 우선 식물 관리
식물 목록, 공간, 물주기 기록, 번식 기록 및 207종 이상의 도감 데이터는 Android Room과 DataStore를 통해 **100% 기기 내에 저장** 됩니다. 조도 측정은 로컬 `TYPE_LIGHT` 센서만 사용하며 외부로 전송되지 않습니다.

## 2. 광고 제로 & 추적기 제로
버던트펄스에는 **광고 SDK**, **행동 분석 도구**, **서드파티 추적 라이브러리** 가 전혀 포함되어 있지 않습니다.

## 3. 오픈소스 오프라인 모드 (`foss` 플레이버)
오픈소스 `foss` 빌드(F-Droid, IzzyOnDroid, GitHub Releases)는 **`INTERNET` 권한을 전혀 요청하지 않습니다**. 모든 데이터와 JSON 백업은 로컬 저장소에만 유지됩니다.

## 4. 선택적 클라우드 동기화 (`play` 플레이버)
로그인은 전적으로 선택 사항입니다. Google Play 버전에서 Google 또는 이메일로 로그인할 경우 암호화된 세션과 백업이 격리된 Firestore(`verdant-pulse`)에 저장되며 **설정** 에서 언제든 영구 삭제할 수 있습니다.

## 5. 로컬 제어 및 데이터 이동성
설정에서 언제든 JSON 내보내기/복원, 캐시 정리, 클라우드 계정 영구 삭제가 가능합니다.

## 6. 정보 제공 면책 조항
버던트펄스는 참고용 관리 주기와 독성 정보를 제공하며, 반려동물이 잎을 섭취한 경우 반드시 수의사와 상담해야 합니다.
