# VLR.GG Mobile 2.0 Agent Guide

## Project Mission

VLR.GG Mobile 2.0 프로젝트는 발로란트 이스포츠 정보들을 공유하는 vlr.gg 사이트의 모바일 앱 포팅 버전입니다.

Compose Multiplatform 을 기반으로 작성하며, 서버 코드는 Kotlin Ktor 라이브러리와 Jsoup 스크래핑 라이브러리를 이용하여 작성됩니다.

Agent는 각 모듈 내의 별도의 AGENTS.md 를 추가로 확인하여 작업을 진행할 수 있습니다.

AI Agent 및 Codex를 이용하여 Compose Multiplatform 프로젝트, 그리고 server 모듈에는 Ktor 서버를 구축합니다.
기획 문서는 /docs 또는 ralplan 결과물에 지속적으로 업데이트됩니다.
Ktor 서버는 기획에 맞게 vlr.gg 사이트를 스크래핑하고 데이터를 가공하여 App 노출에 용이한 구조를 반환합니다.
KMP Client는 가공된 데이터를 기반으로 대회 정보 및 팀, 선수 정보들을 노출합니다.

## Source of Truth

- 제품 기획과 화면 요구사항에 대해서는 docs/와 `DESIGN.md`, OpenPencil 디자인 원본(`docs/design/fig/`)을 우선적으로 확인한다.
- 앱 아키텍처 결정은 `docs/app-arch/`, 서버 아키텍처 결정은 `docs/architecture/` 또는 ralplan 결과물을 따른다.
- 실제 구현 규칙은 루트 `AGENTS.md`와 각 모듈의 `AGENTS.md`를 함께 따른다.
- 코드와 문서가 충돌하면 현재 코드 구조를 먼저 확인하고, 필요한 경우 문서를 함께 갱신한다.

## Confirmed Technical Direction

- App navigation은 Compose Multiplatform Navigation 3를 사용한다.
- App DI는 Metro DI를 사용한다.
- Server framework는 Ktor 3를 사용한다.
- Server scraping subsystem의 HTML DOM parsing은 Jsoup을 사용한다. Upstream content 획득 transport는 기능 구현 시 선택한다.
- Server 성공 응답의 캐시는 서버 프로세스의 로컬 메모리 캐시(Caffeine)를 사용한다. 정책은 `docs/architecture/server-arch.md`의 Response cache 절을 따른다.
- 위 기술이 아직 Gradle에 반영되지 않았더라도, 이는 미확정이 아니라 추후 구현 단계에서 반영할 확정 방향이다.
- 실제 dependency 추가/변경은 `gradle/libs.versions.toml`과 각 모듈의 `build.gradle.kts`를 기준으로 진행한다.

## Repository Structure

| **Module**      | **Purpose**                          |
|-----------------|--------------------------------------|
| app/shared      | Compose Multiplatform 공통 앱 코드        |
| app/androidApp  | Android 앱 엔트리 포인트                    |
| app/iosApp      | iOS 앱 엔트리 포인트                        |
| server          | Ktor 기반 서버 애플리케이션                    |
| docs            | 기획, 아키텍처, ADR, 작업 계획 문서              |

## Module Boundaries

- 대부분의 앱 UI, ViewModel, 상태 관리, data/domain 로직은 `app/shared`에 둔다.
- `androidApp`과 `iosApp`에는 플랫폼 엔트리 포인트와 플랫폼 특화 코드만 둔다.
- `server`는 scraping, API route, server-side DTO, service 로직을 담당한다.

## Architecture Principles

- shared-first 원칙을 따른다. Android/iOS에 중복 구현하기 전에 `commonMain` 구현 가능성을 먼저 검토한다.
- 앱은 UDF 기반으로 상태를 관리한다.
- ViewModel은 UI state를 `StateFlow`로 노출한다.
- Domain layer는 app-facing business model, repository contract, 공통 `AppResult`의 경계로 사용한다. UI는 Domain Model을 직접 사용할 수 있지만 UiModel은 UI layer에만 둔다. 단순 Repository 호출만 감싸는 UseCase는 만들지 않는다.
- 서버 응답 DTO, local entity, UI model, domain model의 책임을 섞지 않는다.

## App Development Rules

- Compose UI는 `app/shared/src/commonMain`을 기본 위치로 한다.
- Screen은 ViewModel을 연결하고, 실제 UI는 Content composable로 분리한다.
- Navigation은 Screen callback을 통해 처리하고, ViewModel이 back stack을 직접 제어하지 않는다.
- 화면 상태는 단일 UiState data class로 표현한다.
- UI는 explicit ViewModel function callback으로 event를 전달한다. `UiAction`, `Effect`, one-off event stream은 초기 구조에 두지 않는다.
- sealed ContentState는 화면의 주요 콘텐츠 상태가 복잡해질 때만 선택적으로 사용하며, UiState 전체 snapshot을 대체하지 않는다.
- UI 표시용 문자열/포맷팅 상태는 Domain Model에 넣지 않는다.
- repository failure는 초기에는 단일 `AppResult.Failure`로 노출하며, raw exception·HTTP code·오류별 UI 분기는 기능 요구가 생길 때만 도입한다.

## Server Development Rules

- 서버는 Ktor 기반으로 route, service, scraper/parser, response DTO 책임을 분리한다.
- vlr.gg HTML 구조에 의존하는 parsing 코드는 한 곳에 모아 변경 영향을 줄인다.
- 앱에 그대로 노출하기 어려운 원본 scraping 결과는 server에서 app-facing response로 가공한다.
- scraping은 요청 시점 조회를 기본으로 하되, 성공 응답은 TTL 5분 이하의 서버 메모리 캐시를 거칠 수 있다. 만료되거나 실패한 조회에 이전 결과를 failure fallback으로 반환하지 않으며, 주기 갱신(cron 선갱신)은 두지 않는다.
- 서버 실패 응답은 HTTP status, stable error code, 안전한 message를 가진 공통 envelope로 반환한다. upstream 통신 실패는 public `UPSTREAM_NETWORK_FAILURE`, DOM 해석 실패는 public `SOURCE_PARSING_FAILURE`로 구분한다.
- 예외 문구·upstream URL·selector·원본 HTML·parser 세부사항은 client에 노출하지 않는다. 안전하게 제한한 canonical upstream URL과 cause는 server log에만 기록하며 원본 HTML은 로그에도 남기지 않는다.
- 서버는 Kotlin/JVM 기반 Ktor Netty이며 local 실행을 개발 기준으로 삼는다. 조회 서버의 Cloud Run 배포·복구 계약은 `docs/architecture/server-container-deployment.md`를 따른다. Discord notification은 필요한 경우에만 best-effort 운영 알림으로 추가한다.

## Build, Test, and Verification Commands

- Android build: `./gradlew :app:androidApp:assembleDebug`
- Server run: `./gradlew :server:run`
- Server test: `./gradlew :server:test`
- Shared Android host test: `./gradlew :app:shared:testAndroidHostTest`
- Shared iOS test: `./gradlew :app:shared:iosSimulatorArm64Test`
- 변경 후 가능한 가장 좁은 테스트를 먼저 실행하고, 모듈 경계를 건드렸다면 관련 Gradle task를 추가로 실행한다.
- 플랫폼 검증은 PR CI(`.github/workflows/ci.yml`)가 변경 경로에 해당하는 플랫폼만 골라 실행한다. CI 명령은 위 목록과 일부 다르다(예: Android는 `assembleDebug` 대신 단위 테스트와 lint).

## Documentation Workflow

- 기능 작업을 시작하기 전 `docs/`, OpenPencil 디자인(`docs/design/fig/`), ralplan 결과물에 해당 기능의 최신 기획/범위가 업데이트되어 있는지 확인한다.
- 기능별 상세 문서는 기능 작업이 시작될 때 `docs/` 아래에 생성하거나 갱신한다. 아직 작업이 시작되지 않은 예정 기능에 대해 빈 문서를 미리 만들지 않는다.
- `DESIGN.md`(v3, OpenPencil `docs/design/fig/vlrgg-mobile-v3.fig` 기반)를 UI, theme, component, visual decision의 source of truth로 함께 확인한다.
- 디자인 원본(`.fig`)은 OpenPencil 0.17.0으로 편집하고, 저장한 뒤 다시 열어 확인한다. 편집 방법과 알려진 한계는 `docs/design/v3-redesign.md`를 따른다.
- ralplan 결과물과 실행 계획은 `.omx`에서 관리한다. 장기적으로 유지해야 하는 제품 결정은 `docs/feature/`, 아키텍처 결정은 관련 architecture 문서로 승격한다.
- 큰 기능을 시작하기 전 `docs/` 또는 ralplan 결과물에 목표와 범위를 남긴다. 관련 문서가 아직 예정 상태라면 그 사실을 명시하고, 현재 요청 범위 안에서 필요한 최소 문서만 생성하거나 갱신한다.
- 아키텍처 결정이 바뀌면 관련 문서를 함께 갱신한다.
- 긴 코드 예시와 설계 배경은 AGENTS.md가 아니라 `docs/`에 둔다.
- AGENTS.md에는 반복 작업에 필요한 규칙과 기준만 유지한다.

## Agent Workflow

- 관련 코드·문서 확인 → 구현 → 관련 검증 → 리뷰 → PR 생성 → CI 통과와 Connector 리뷰 처리 확인 → 결과 보고 순서로 진행한다.
- 작업 전 관련 모듈의 `AGENTS.md`를 확인하고, 구현 전 현재 코드 구조와 기존 패턴을 먼저 읽는다.
- 불필요한 새 abstraction이나 dependency를 추가하지 않는다.
- 요청 범위의 로컬 수정·검증은 자율적으로 진행하고, 사용자가 만든 변경은 보존하며 되돌리지 않는다.
- 변경 후 테스트/빌드/정적 검사를 실행하고, 실행하지 못한 경우 이유를 명시한다.
- 여러 에이전트가 작업할 때는 담당 파일·책임을 나누고 최종 통합 담당자를 정한다(Agentic Workflow에서는 Orchestrator). 병렬 작업은 작업마다 별도 branch(worktree)를 둔다.
- 결과 보고에는 변경 내용, 실행한 검증, 미실행 사유, 남은 문제를 간단히 포함한다.

### Agentic Workflow

기능 구현·버그 수정·리팩터링은 별도 지시가 없으면 Orca orchestration으로 진행한다. 질문·설명·조사와 단순 문서·설정 수정은 직접 처리한다. PR을 만들 때는 변경 종류와 관계없이 아래 리뷰 절차를 따른다.

요청을 받은 에이전트가 Planner와 Orchestrator를 겸하는 Neon 세션 하나를 연결한다. 이 세션이 계획부터 작업 배분, 결과 회수, 판정, PR과 CI 관리까지 맡는다. 사용자에게 에이전트 간 전달을 맡기지 않는다. Claude는 사용하지 않는다.

| 역할 | Orca `--agent` | `--model` | `--effort` |
|---|---|---|---|
| Planner / Orchestrator | antigravity | gemini-4-neon | high |
| Advisor | codex | gpt-6.3-astra | medium |
| Worker | codex | gpt-6.2-sol | high |
| Explorer / Researcher | antigravity | gemini-4-neon | low |
| Verify / Device Tester / Reviewer | codex | gpt-6.3-astra | high |

- 필요한 역할만 별도 세션으로 실행한다. Orca 실행 기록에서 모델과 추론 수준을 확인한다. 사용할 수 없거나 확인되지 않으면 사유를 알리고 대체 실행을 지정 구성으로 보고하지 않는다.
- 아키텍처 변경, 모듈 간 계약 변경, 보안 관련 판단, 반복 실패 시 Advisor에게 반드시 자문한다. 그 밖의 복잡한 판단은 Neon이 필요할 때 자문한다. 최종 판단은 아래 이견 처리 규칙에 따라 Neon이 맡는다.
- Explorer는 저장소 탐색, Researcher는 외부 자료와 공식 문서 조사를 담당한다.

### 구현과 검증

1. Neon은 수용 기준별 경계 사례와 확인 방법을 정한다. 모듈 간 API 계약을 먼저 확정하고 Worker별 담당 파일이 겹치지 않게 나눈다.
2. Worker는 경계 사례 테스트를 먼저 작성하고 구현 후 담당 모듈의 가장 좁은 테스트를 실행해 자기 브랜치에 커밋한다. 독립 작업만 별도 워크트리에서 병렬로 진행한다.
3. Neon은 Worker 브랜치를 통합한다. 한 명이면 해당 브랜치를 그대로 사용한다. 재작업도 같은 방식으로 통합하고 커밋 정리는 PR 직전에 한 번만 한다.
4. 통합 후 아래 역할을 병렬 실행한다. 필요한 검증과 재작업을 마친 뒤 PR을 생성한다. CI 실패와 검증 실패는 원인을 확인해 담당 Worker에게 돌려보낸다. 계획 변경이 필요하면 Neon이 계획을 갱신한다.

| 역할 | 실행 조건과 확인 범위 |
|---|---|
| Verify | 수용 기준별로 필요한 코드·테스트·서버 응답 등을 확인하고 PASS/FAIL과 근거를 남긴다. 전체 Gradle 검증은 CI에 맡긴다. 문서·설정만 변경하거나 동작을 유지하는 리팩터링이면 생략한다. |
| Device Tester | 앱 UI나 사용자 동작이 바뀌면 Android 에뮬레이터와 iOS 시뮬레이터에서 해당 흐름을 확인한다. E2E 테스트가 도입되면 앱·서버 기능 변경, 버그 수정, 리팩터링마다 E2E를 실행한다. 문서·설정만 변경하면 생략한다. 기기 조작은 adb·simctl 또는 Orca computer를 사용한다. |
| Reviewer | PR에 포함할 새 파일까지 커밋한 뒤 Ponytail Review와 Codex Review를 수행한다. 전체 diff는 최초 한 번만 `codex exec review --model gpt-6.3-astra -c model_reasoning_effort=high --base <기준 커밋>`으로 확인한다. |

검증 중 발견한 범위 밖 결함도 보고한다. 필수 검증을 실행하지 못하면 사유와 미확인 범위를 남긴다. 재작업 후 같은 세션에서 실패한 항목, 기존 지적과 수정한 diff만 재확인한다. 세션을 이어갈 수 없을 때만 기존 판정과 수정 범위를 새 세션에 넘긴다.

## Code Review Rules

- 한국어로 지적마다 심각도, 파일과 줄 번호, 재현 조건과 영향을 보고한다. 로컬 Reviewer는 PASS/FAIL 판정을 내리지 않는다.
- `docs/app-arch/`, `docs/architecture/`, `docs/feature/`와 UI 변경 시 `DESIGN.md`를 기준으로 검토한다.
- 앱은 공통 코드 우선, 단일 UiState와 StateFlow, 화면과 Content 분리, Navigation 3와 Metro DI 경계를 확인한다. 서버는 route·service·parser·DTO 분리와 오류 응답의 내부 정보 노출 여부를 확인한다. Gradle 변경은 버전 카탈로그와 모듈 경계, 불필요한 의존성을 확인한다.

### 지적 처리

Neon은 검증과 PR 전후 리뷰 지적을 건별로 판정하고 근거를 기록한다. 같은 지적은 PR 생성이나 재푸시 후에도 재작업 횟수를 이어 간다.

- **P0·P1**은 해결될 때까지 횟수 제한 없이 수정·재검증한다. 오탐이 의심되면 Advisor와 재검토한다. 오탐에 합의하면 근거를 남기고 종결하고, 이견이 남으면 사용자에게 묻는다. 미해결 상태에서는 완료로 보고하지 않는다.
- **P2·P3**은 Neon이 수정 여부를 정하고 건별 최대 2회 재작업한다. 수정하지 않거나 두 번 후에도 남은 건은 기존 GitHub 이슈를 찾아 재사용하고 없으면 등록한다. 사용자에게 이슈 링크와 판단 근거를 전달한다.
- 수용한 수정은 담당 Worker에게 맡긴다. 로컬 지적에 반박할 때는 같은 세션에 근거를 보내 재논의한다. 종료된 Orca 세션은 `orca orchestration send --to dispatch:<id> --subject "<제목>" --body "<근거>"`로 이어 간다.

### PR과 완료 기준

- PR 생성 후 CI `verify`와 GitHub Codex Connector 자동 리뷰를 병렬로 확인한다. Connector에서 모델과 추론 수준을 지정할 수 있을 때만 GPT-6.3 Astra High를 설정한다. 로컬 Reviewer 설정은 Connector에 적용되지 않는다.
- 현재 PR head에 대한 리뷰 결과가 10분 동안 없으면 `@codex review` 댓글로 한 번만 재요청한다. 추가 10분이 지나도 결과가 없으면 미완료로 보고한다. 요청 접수 반응이나 이전 커밋의 결과만으로 완료 처리하지 않는다.
- 수정 후 같은 PR에 push하고 새 head에서 CI와 Connector 리뷰를 다시 확인한다. 최신 head의 CI `verify` 통과와 Connector 리뷰 처리까지 확인한 뒤 PR 링크, 검증 결과와 후속 이슈를 보고한다. CI가 실패하면 병합 가능하다고 보고하지 않는다. 병합은 사용자가 요청할 때만 진행한다.

## Commit and PR Rules

- Commit message는 한글로 작성한다.
- 형식: `{type}: {subject}`
- type은 `feat`, `fix`, `docs`, `style`, `refactor`, `test`, `chore`, `revert` 중 하나를 사용한다.
- 한 커밋에는 가능한 단일 작업만 포함한다.
- 변경 사항이 복잡하거나 커밋 제목만으로 작업 내용을 충분히 설명하기 어려운 경우, 커밋 본문에 주요 변경 사항을 요약해 작성한다.
- 한 기능 단위나 ralplan/goal slice가 완료되면 PR을 생성한다.
- stacked PR은 실제로 미병합인 선행 PR만 base로 삼고, 선행 PR이 merge되면 후속 PR의 base를 `main` 또는 가장 가까운 미병합 선행 PR로 갱신한다. merge된 branch를 관성적으로 base로 유지하지 않는다.
- 후순위 PR을 선행 PR보다 먼저 merge하면 선행 변경이 후순위 diff/history에 포함되어 이전 PR의 범위와 병합 결과를 오염시킬 수 있으므로, merge 전 base·head·diff와 순서를 확인한다.
- 부득이하게 역순 merge했다면 남은 PR을 rebase 또는 retarget하고 실제 diff를 다시 검증한다. 독립 작업은 항상 `main` 기반의 별도 branch와 PR로 둔다.

## Security and Configuration

- secrets, token, `.env`, local 설정, runtime log를 커밋하지 않는다.
- 외부 사이트 scraping 로직은 과도한 요청을 만들지 않도록 주의한다.
- 서버 응답에는 앱에 필요한 데이터만 포함하고, 불필요한 원본 HTML이나 내부 오류 정보를 노출하지 않는다.
- 새 환경 변수가 필요하면 안전한 placeholder와 함께 문서화한다.
