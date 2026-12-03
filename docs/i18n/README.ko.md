# 버던트펄스 (VerdantPulse)

**오프라인 반려식물 물주기 리듬, 실시간 조도계 및 번식 일지 — 광고 없음, 100% 오프라인 우선.**

> **언어:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | **한국어** | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

버던트펄스(`io.appfactory.verdantpulse`)는 Kotlin, Jetpack Compose, Material 3, Room, DataStore 및 Jetpack Glance로 구축된 오픈소스 Android 반려식물 앱입니다.

---

## 주요 기능

### 무료 등급 (100% 오프라인, 광고 없음)
- 무제한 반려식물 인벤토리 추적
- 계절별 증발산 물주기 엔진 (남반구 지원)
- `TYPE_LIGHT` 센서를 활용한 실시간 Lux & FC 조도계
- 반려동물 안전 필터가 포함된 207종 이상의 오프라인 도감 카드
- 오늘의 대기열 + Glance 위젯, 빠른 타일 및 바로가기
- 로컬 JSON 백업 및 복원

### Pro 온실 스튜디오
- 비교 슬라이더가 포함된 번식 및 성장 스튜디오
- 겨울 휴면기 자동 중지 기능이 있는 NPK 비료 및 분갈이 플래너
- 다중 공간 미기후 매트릭스
- 인쇄용 PDF & PNG 돌봄 시트 생성기

---

## 개인정보 및 플레이버 아키텍처 (`foss` vs `play`)

- `foss`: F-Droid / IzzyOnDroid / GitHub Releases — 100% offline, zero `INTERNET` permission, zero Google Play Services / Firebase.
- `play`: Google Play — offline-first core with optional Google Sign-In / Email & Firestore sync (`verdant-pulse` named database).

---

## 소스에서 빌드하기

```bash
./gradlew testFossDebugUnitTest assembleFossDebug
./gradlew assembleFossRelease assemblePlayRelease
```

---

## 라이선스

[Apache License 2.0](../../LICENSE) 라이선스를 따릅니다.
