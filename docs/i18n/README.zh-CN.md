# 翠脉 (VerdantPulse)

**离线室内植物养护节律、实时照度计与扦插日记——零广告、零强制订阅、100% 离线优先。**

> **语言:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | **简体中文** | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

翠脉 (`io.appfactory.verdantpulse`) 是一款基于 Kotlin、Jetpack Compose、Material 3、Room、DataStore 与 Jetpack Glance 构建的开源 Android 植护应用。

---

## 核心功能

### 免费版（100% 离线，零广告）
- 无限室内植物档案管理
- 季节性蒸腾计算引擎（支持南半球季节）
- 基于 `TYPE_LIGHT` 传感器的实时 Lux 与 FC 照度计
- 内置 207+ 离线植物百科卡与宠物安全筛选
- 今日队列 + Glance 桌面小组件、快捷设置磁贴与快捷方式
- 本地 JSON 备份与恢复

### Pro 温室工作室
- 带交互式前后对比滑块的扦插与生长实验室
- 含冬季休眠自动暂停的 NPK 施肥与换盆规划
- 多房间微气候矩阵
- 可打印的代养指南 PDF 与 PNG 卡片生成器

---

## 隐私与双渠道架构 (`foss` vs `play`)

- `foss`: F-Droid / IzzyOnDroid / GitHub Releases — 100% offline, zero `INTERNET` permission, zero Google Play Services / Firebase.
- `play`: Google Play — offline-first core with optional Google Sign-In / Email & Firestore sync (`verdant-pulse` named database).

---

## 从源码构建

```bash
./gradlew testFossDebugUnitTest assembleFossDebug
./gradlew assembleFossRelease assemblePlayRelease
```

---

## 开源协议

基于 [Apache License 2.0](../../LICENSE) 协议开源。
