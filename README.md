# FreeTurn AWG

Объединённый Android-клиент **FreeTurn v6.2.0** + **Standalone AmneziaWG** (`amneziawg-go/v3 v3.1.20261116`) в одном монорепозитории (`app/` + `core/`).

## Возможности
- **FreeTurn v6.2.0** (`core/` на базе `free-turn-proxy v5.1.0`): TURN-прокси и встроенный WG/AWG поверх TURN-релея.
- **Standalone AmneziaWG**: отдельная вкладка в нижней панели навигации для прямых WireGuard/AmneziaWG туннелей без TURN-релея.
- **Фильтрация по доменам и зонам** (Smart DNS + `TUNRouter`, дефолт `ru, рф, su`): общие правила split-tunnel для FreeTurn и Standalone AmneziaWG.
- **Автофетчер WARP-конфигов** (`warp-generation-config.github.io`): 5 fallback-зеркал, все локации (`def`, `PL`, `DE`, `NL`, `FI`, `EE`, `LV`, `RU`, `LTE`), пресеты `AWGm1` / `AWGm2` (с генератором QUIC SNI-маски) / `AWGm3`, DNS, IPv6, MTU, Keepalive, Exclude LAN, опции AWG 3.0 / 3.1. Доступен и в AmneziaWG, и в настройке WG поверх TURN.
- **Отдельный `applicationId`**: `com.freeturn.awg` (ставится рядом с оригинальным FreeTurn).

## Сборка
Сборка выполняется в GitHub Actions (`.github/workflows/build.yml`) с кэшированием Go/gomobile toolchain, готового `freeturn.aar` (включая `arm64`, `arm`, `amd64`) и Gradle.
