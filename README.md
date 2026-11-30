# Wend by Jinatra

[![Build checks](https://github.com/CodeByLiad/wend/actions/workflows/engine.yml/badge.svg)](https://github.com/CodeByLiad/wend/actions/workflows/engine.yml)
[![License: GPLv3](https://img.shields.io/badge/license-GPLv3-blue.svg)](LICENSE)

Wend is a free, open-source Android day planner that plans and tracks your day
and rebuilds the plan when life gets in the way. The product is designed to keep
personal data on your phone, with optional on-device AI planned for later work.

**Current status: production planner development, not a qualified release.** The
pure Kotlin/JVM scheduling engine is implemented and tested. The Android app now
saves starter routines and its first day in encrypted local storage, shows Today
using the real clock, and persists schedule history and exact undo across restarts.
The existing editorial visual system is described in [`DESIGN.md`](DESIGN.md).

Routine/activity editing, reminders, tracking, model management and later features
are still being implemented in phase order. Phone/model qualification and release
gates remain open. The owner cancelled the Phase 0 two-week people study; it is
waived, not reported as a successful study. See [implementation status](docs/IMPLEMENTATION.md)
and the [current handoff](docs/HANDOFF.md) for the active branch and verified scope.

A planner evaluation harness contains 150 frozen English requests, strict command
validation, first-pass and corrected scoring, and an opt-in on-device runner.
Model-selection and RAM-tier conclusions remain pending.

A separate Phase 0 companion probe provides local chat and manually saved facts,
persisted in a Keystore-encrypted private file. It is a research tool, not a
qualified model or the Phase 2 companion. See [the probe and cancelled study protocol](docs/companion-probe.md).

## What the engine does

- Places fixed, flexible and optional activities using priorities, windows and dependencies.
- Handles late wake-ups, overruns, moves, skips, additions, explicit activity edits and bedtime changes.
- Keeps missed, dropped and unplaced activities dormant until explicitly retried.
- Returns proposals with typed changes, explanations, conflicts and validation errors.
- Carries the exact previous day in every proposal so the caller can undo changes.
- Uses only its arguments: no clock access, randomness, I/O or Android dependencies.

The engine uses whole minutes since midnight on the plan date, on a five-minute
grid. Values beyond 1440 represent the next day. `now` is always supplied by the
caller, and proposals are applied by the caller.

## Build and test

Install **JDK 21** and the Android SDK (platform 37.0, NDK 28.2.13676358 and CMake
3.22.1), set `ANDROID_HOME`, and clone the repository. The checked-in Gradle wrapper downloads
the build tools; a separate Gradle installation is not needed. Development currently
lives on stacked branches; use the branch named in `docs/HANDOFF.md` for the app
snapshot.

```sh
git clone https://github.com/CodeByLiad/wend.git
cd wend
./gradlew build
./gradlew test
./gradlew :core:engine:test
./gradlew lint
./gradlew spotlessCheck
```

On Windows, replace `./gradlew` with `.\gradlew.bat`. To format Kotlin sources
and build scripts, run `./gradlew spotlessApply`. Engine-only tests still run without
compiling the native runtimes.

Tests include all 30 worked examples, full-state assertions for unchanged blocks,
randomized checks for every engine guarantee, and focused command/validation
regressions. HTML test results are generated at
`core/engine/build/reports/tests/test/index.html`.

## Repository guide

| Path | Contents |
| --- | --- |
| [`core/engine`](core/engine) | Pure Kotlin engine and Kotest tests |
| [`core/data`](core/data) | Production Room/SQLCipher storage, settings and transactional ChangeLog/undo |
| [`core/ai`](core/ai) | Local model import, LiteRT-LM and pinned llama.cpp adapters |
| [`core/designsystem`](core/designsystem) | Compose theme, bundled Source Serif 4 and shared components |
| [`feature/today`](feature/today) | Saved Today, engine proposals and undo; synthetic preview fixtures |
| [`feature/planner`](feature/planner) | First-day setup and starter-routine creation |
| [`app`](app) | Android app shell with encrypted storage (`foss` and `gms` flavours) |
| [`tools/benchmark`](tools/benchmark) | Bare Android model benchmark app |
| [`tools/companion`](tools/companion) | Disposable chat probe with encrypted local history and explicit saved facts |
| [`tools/eval`](tools/eval) | Frozen 150-request corpus, command decoder and evaluation scorer |
| [`docs/evaluation-protocol.md`](docs/evaluation-protocol.md) | Targets, scoring policy and private on-device execution |
| [`docs/benchmark-protocol.md`](docs/benchmark-protocol.md) | Measurement definitions, device protocol and build instructions |
| [`docs/engine-spec.md`](docs/engine-spec.md) | Authoritative behavior and 30 worked examples |
| [`docs/engine-implementation.md`](docs/engine-implementation.md) | API, small implementation choices and verification coverage |
| [`docs/PRD.md`](docs/PRD.md) | Product requirements by phase |
| [`docs/architecture.md`](docs/architecture.md) | Long-term technical context |
| [`AGENTS.md`](AGENTS.md) | Project rules |
| [`CLAUDE.md`](CLAUDE.md) | Claude Code entry point for shared project instructions |
| [`docs/HANDOFF.md`](docs/HANDOFF.md) | Current branch, verified work, decisions and next steps for Claude/Codex |

Only the engine may change planned block times. Later modules must send it commands
and apply its proposals. The permanent Android package ID is `com.jinatra.wend`.

## Contributing

Contributions are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md), the project
rules and the engine spec first. Please keep changes within the current phase;
report contradictions in the spec before changing expected example results.

Use [GitHub issues](https://github.com/CodeByLiad/wend/issues) for reproducible bugs
and focused proposals. Successful GitHub Actions runs publish `wend-benchmark-debug`, `wend-app-foss-debug` and `wend-companion-probe-debug` artifacts. These are development artifacts, not production releases. See the
[handoff](docs/HANDOFF.md) for the active branch and stacked PRs.

## License and trademarks

Wend's source code is licensed under the **GNU General Public License, version 3**.
See [LICENSE](LICENSE) for the complete text.

The **Wend name and logo are Jinatra trademarks** and are not covered by the
source-code license. The GPLv3 license does not grant trademark rights.
