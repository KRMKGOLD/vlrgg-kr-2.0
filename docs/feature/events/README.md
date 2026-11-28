# Events

## 목적과 사용자 가치

Events 기능은 사용자가 Valorant 대회의 현재 진행 상태를 훑고, 선택한 Event의 경기·뉴스·통계를 탭으로 탐색하게 한다. Event List는 진행 중·예정·종료/중단 Event를 구분하는 진입점이며, Event Detail은 `Matches`(기본), `News`, `Stats` 탭을 연결하는 허브다.

이 문서는 제품 동작을 정의한다. 색상, 타이포그래피, 공통 컴포넌트와 접근성 기준은 루트 [`DESIGN.md`](../../../DESIGN.md)를 따른다.

## 구현 상태

목록·상세·Matches·News·Stats 서버 API와 앱 화면, 탭별 상태·복원, Matches/Search 진입 경로가 구현되어 있다. v3 화면(`.pen` `40`·`41`)을 적용했다(2026-11-12): 한국어 그룹 제목과 개수, 로딩 스켈레톤, 경기 탭 날짜 헤더, 한국어 기간·게시일. 앱은 2026-11-10 계약 field(`startDate`·`endDate`, Event Matches `date`, Event News `publishedDate`)를 받아 표시하고, 서버도 이 field를 구현했다(2026-11-29). field가 없으면 원문을 표시한다. 자동화 검증은 완료됐지만 Android/iOS 실기기 접근성 검증은 남아 있다.

## MVP 범위

Events는 Phase 3 기능이며 Phase 1~5 전체로 구성되는 1차 MVP에 포함된다.

### Event List

- VLR.GG Events의 `All` 기준 첫 페이지만 제공한다.
- Event를 `진행 중`, `예정`, `종료 · 중단` 상태 그룹으로 구분한다.
- 각 항목은 Event를 식별하고 상태를 판단하는 데 필요한 요약 정보를 제공한다.
- 항목 선택 시 Event Detail로 이동한다.

### Event Detail

- Event 기본 정보
- `Matches`, `News`, `Stats` 탭 (`Matches` 기본, 화면 라벨은 `경기`·`뉴스`·`통계`)
- Match 선택 시 Match Detail 이동
- News 선택 시 News Detail 이동
- Stats의 pinned Player identity cell 선택 시 Player Detail 이동

## 명시적 제외 범위

- Event List 2페이지 이후의 페이지네이션
- VCT, VCL, Game Changers, Americas, EMEA, Pacific, China 필터
- Overview 확장 콘텐츠
- 브래킷
- 참가 팀 전용 섹션
- Agent 통계
- 고급 통계
- Team Detail 또는 Player Detail에서 Event로 직접 이동하는 경로

## 진입과 종료 내비게이션

### 진입

- 기본 진입: 하단 `Events` 탭
- Event List row 선택 시 Event Detail route를 push

### 후속 진입 경로

- Matches의 Event 참조
- Search의 Event 결과

Team Detail과 Player Detail은 1차 MVP에서 Event로 직접 연결하지 않는다.

### 종료와 하위 이동

- Event Detail의 Match를 선택하면 Match Detail을 push한다.
- Event Detail의 News를 선택하면 News Detail을 push한다.
- 뒤로 가기는 직전 화면과 Event Detail의 탭별 목록 위치·필터·탭 상태를 복원한다.
- 공유 Top App Bar의 Search 액션은 하단 `Events` 탭에서 진입한 Event List/root에만 노출한다. Event Detail은 Back-only다.

## 화면과 콘텐츠 계층

### Event List

1. 공유 Top App Bar와 Search 액션
2. `진행 중`
3. `예정`
4. `종료 · 중단`
5. 각 상태 그룹의 Event 요약 목록

그룹 제목 옆에는 그룹의 Event 수를 표시하고, 빈 그룹은 개수 없이 제목과 빈 안내를 둔다. Event 행의 기간은 `9월 12일 ~ 10월 4일`처럼 표시하고 낭독은 `9월 12일부터 10월 4일까지`로 한다.

세 상태 그룹은 항상 표시한다. 비어 있는 상태 그룹은 빈 안내를 표시하고 다른 그룹에 데이터가 있다면 화면 전체 오류로 취급하지 않으며, 전체 목록이 비었는지는 명확하게 구분한다.

### Event Detail

1. Back-only Top App Bar
2. Event 기본 정보와 현재 상태
3. `Matches` 탭
4. `News` 탭
5. `Stats` 탭

탭별 loading, empty, error와 scroll position을 독립 보존한다. Matches가 기본 탭이며 Event identity는 탭 전환·재시도 중에도 유지한다.

## 노출 데이터

### Event 요약

- 안정적인 Event 식별자
- Event 이름
- Event 상태: 진행 중, 예정, 종료 또는 중단
- 목록에서 제공되는 일정 또는 기간 정보
- 목록에서 제공되는 Event 이미지·지역·시리즈 등 식별 보조 정보가 실제 원본에 존재하는 경우 해당 정보

### Event 기본 정보

- Event 식별자와 이름
- Event 상태
- 원본에 존재하는 일정 또는 기간
- Event를 식별하는 이미지·지역·시리즈 등 기본 메타데이터는 parser contract에서 존재 여부와 선택성을 확인한 뒤 노출한다.
- Event 이미지 URL은 목록과 상세 모두 HTTPS로 정규화해 제공하며, source에 없거나 안전하게 해석할 수 없으면 `null`이다.

### Matches tab (Matches All API source)

- Match 식별자
- 경기 시간과 상태
- 참가 Team
- 스코어 또는 예정 상태
- Match를 선택하는 데 필요한 설명 정보

Match 표시에 관한 세부 규칙은 Match 기능 문서가 소유하며 Event Detail은 같은 요약 표현을 재사용한다. 경기 시각(`time`)·남은 시간·날짜 헤더 표시는 [Matches 앱 표시 규칙](../matches/README.md#앱-표시-규칙)을 따른다. item `date`로 연속한 같은 날짜의 경기를 묶어 Matches 목록과 같은 날짜 헤더를 표시하고, `date`가 없는 응답은 날짜 헤더 없이 표시한다(2026-11-10 결정).
Event 문맥의 `stage`는 wire field가 아닌 UI 문맥명이며 `matches.items[].event.series`를 표시한다. `event.series`가 `null`이면 이 보조 문맥은 생략한다. 현재 API 응답의 Team ID가 없으므로 Team cell은 비클릭 콘텐츠이며 card 전체만 Match Detail을 연다.

### News tab

- News 식별자
- 제목
- 작성자
- 작성 시각

News 표시에 관한 세부 규칙은 News 기능 문서가 소유한다.
News row는 thumbnail/card 없이 divider full-row이며 전체 row가 News Detail을 연다.

### Event 기본 통계

Event Stats는 독립 endpoint/state를 갖는 정식 탭이다. 첫 고정 column은 Player identity이며 `teamAbbreviation`은 그 안의 보조 표기다. Team ID나 Team Detail 이동은 제공하지 않으며 Player identity cell만 Player Detail로 이동한다. metric column만 수평 스크롤하고 metric 순서는 `Rounds`, `Rating`, `ACS`, `K-D`, `ADR`, `KAST`이며 metric cell은 비클릭이다. upstream Stats resource가 정상 응답하면서 `No stats available`을 나타내면 정상 empty state로 처리한다. network 실패, 예상하지 못한 응답, parsing 실패는 통계 없음으로 위장하지 않고 별도 error state와 재시도를 제공한다.

Player Agent Stats와 공통 Table을 사용하며 Event의 긴 목록은 기존 lazy rendering을 유지한다. 위 metric header는 내림차순 → 오름차순 → 정렬 해제로 순환하고 다른 열은 내림차순부터 시작한다. 표시 문자열 대신 domain 숫자를 비교하며, 누락 값은 양 방향 모두 마지막, 동률은 현재 source 순서를 유지한다. 실제 `0`과 누락 표시 `—`를 구분하고 source 목록을 변경하지 않는다.

정렬은 추가 API 요청 없이 화면 UiState와 명시적 callback으로 처리한다. 선택한 열·방향은 탭 전환과 Player 왕복 뒤 보존하고 Event ID별로 분리한다. 같은 대상의 새 데이터에는 현재 선택을 적용하며 해제하면 새 source 순서로 돌아간다. 잘못된 저장 값은 정렬 없음으로 복원한다. 표의 외곽·행·셀 형태는 [`DESIGN.md`](../../../DESIGN.md)를 따르며, 48dp 이상의 header target과 화살표·방향 설명을 제공한다.

## 화면 상태

### Loading

- 최초 진입 시 Event 정체성 또는 Event row의 안정적인 자리를 유지하는 skeleton을 표시한다.
- Event Detail의 섹션을 병렬로 불러오더라도 어떤 섹션이 로딩 중인지 구분한다.

### Empty

- Event List 전체 결과가 없으면 Event가 없다는 안내를 표시한다.
- Event Detail의 Matches 또는 News가 비어 있으면 해당 섹션 안에서 빈 상태를 표시하며 Event Detail 전체를 실패 처리하지 않는다.
- Stats resource가 `No stats available`을 나타내면 값을 `0`으로 추정하지 않고 통계가 아직 없다는 empty state를 표시한다.

### Populated

- Event 상태 그룹과 각 항목의 경계가 명확해야 한다.
- Event Detail에서 Event 기본 정보, Matches, News, 통계를 서로 구분한다.

### Tab-local error

- `GET /api/v1/events/{eventId}/matches`, `/news`, `/stats` 실패는 각각 해당 탭만 Retry 상태로 표시한다. Event identity와 성공한 다른 탭은 유지하며 generic Partial 화면은 만들지 않는다.
- 원본에 존재하지 않는 선택 필드를 임의 값으로 채우지 않는다.

### Error

- Event List의 최초 요청 실패는 유효한 빈 목록처럼 보이지 않는 전체 오류 상태와 재시도 액션을 제공한다.
- `GET /api/v1/events/{eventId}` 실패는 Event Detail 전체를 Initial Error와 Retry로 표시한다. 이 기본 정보 요청이 성공한 뒤 탭 endpoint가 실패하는 경우에는 전체 Error로 전환하지 않는다.
- UI는 raw exception, HTTP status, selector 또는 upstream URL을 노출하지 않는다.

### Stale

- 서버는 이전 scraping 결과를 실패 fallback으로 반환하지 않는다. 성공 응답의 짧은 서버 메모리 캐시(TTL 5분 이하, LIVE 경기가 있는 Event Matches는 더 짧음)는 이와 별개이며 [Response cache](../../architecture/server-arch.md#response-cache)를 따른다.
- 앱이 새로고침 중 기존 화면을 일시 유지하는 정책을 도입하는 경우에만 마지막 갱신 시점과 갱신 중임을 명시한다. 이전 데이터를 최신 데이터처럼 조용히 표시하지 않는다.

## 사용자 인터랙션

- Event 항목 선택: Event Detail 이동
- Match 항목 선택: Match Detail 이동
- News 항목 선택: News Detail 이동
- 당겨서 새로고침 또는 명시적 재시도: 현재 화면 데이터를 다시 요청
- 공유 Top App Bar Search 선택: Search Screen을 현재 화면 위에 push
- 시스템 뒤로 가기: 이전 화면과 탐색 상태 복원
- Event Detail 탭 전환은 성공한 탭을 불필요하게 재요청하지 않으며 각 탭의 scroll position을 보존한다.

MVP에서 제공하지 않는 필터나 브래킷 탭은 비활성 placeholder로 노출하지 않는다.

## 서버 API 계약

Event Detail의 탭별 상태와 독립 재시도를 지원하기 위해 기본 정보, 경기, 뉴스, 통계를 각각 조회한다. `GET /api/v1/events/{eventId}` 실패는 Event Detail 전체 Initial Error+Retry이며, 기본 정보가 성공한 뒤 Matches, News, Stats endpoint 중 하나가 실패하면 Event identity와 성공한 다른 탭을 유지하고 해당 탭만 Retry 상태로 표시한다.

```text
GET /api/v1/events
GET /api/v1/events/{eventId}
GET /api/v1/events/{eventId}/matches
GET /api/v1/events/{eventId}/news
GET /api/v1/events/{eventId}/stats
```

- `matches`는 upstream Event Matches의 `series_id=all` 결과를 사용한다.
- `matches.items`는 Matches 목록의 `MatchSummaryResponse` 계약을 재사용한다. `event`는 현재 Event의 `id`와 이름을 담고, Event 내부 단계 표시는 `event.series`에 둔다. `time`(`timeLabel`의 ISO local time)도 같은 의미로 채운다. 응답은 날짜 그룹 없이 원본 순서의 목록이며, 2026-11-10 계약으로 각 item에 원본 날짜 그룹의 `date`를 추가한다(서버 2026-11-29 구현). [Matches 날짜·시간 계약](../matches/README.md#날짜시간-계약)을 따른다.
- Events 목록·Event Detail의 `dateLabel`은 원문 기간 문자열이다(목록 `Nov 5—16`, 상세 `Sep 13 – Dec 25, 2026`). 2026-11-10 계약으로 서버가 `startDate`·`endDate`(연도 없는 month-day)를 추가하고 앱은 한국어로 표시한다([한국어 표시 확장](../matches/README.md#한국어-표시-확장-2026-11-10)). Event Detail bracket의 unix timestamp는 서버가 bracket을 파싱하지 않아 사용하지 않는다.
- Event Detail 원본에는 상태가 항상 존재하지 않으므로 상세 응답의 `status`는 선택 값이다. 목록 응답의 상태 그룹은 필수다.
- Event News 원본에는 작성자가 항상 존재하지 않으므로 Event News 요약의 `author`는 선택 값이다. 제목, canonical News reference, 작성 시각은 필수다.
- 섹션 하나의 network 또는 parsing 실패가 다른 섹션의 성공 응답을 대체하지 않는다. 각 실패는 공통 오류 envelope로 독립 반환한다.

## Upstream 및 parser 참고

제품 화면의 app route/API endpoint와 아래 VLR.GG upstream URL을 혼동하지 않는다.

```text
https://www.vlr.gg/events
https://www.vlr.gg/events/?page=2
https://www.vlr.gg/event/2955/esports-world-cup-2026-pacific-qualifier
https://www.vlr.gg/event/stats/2955/esports-world-cup-2026-pacific-qualifier
```

- MVP Event List는 `All` 첫 페이지를 대상으로 하며 `?page=2`는 향후 페이지네이션 분석용 예시다.
- Event 상태와 섹션 존재 여부는 표시 텍스트만 가정하지 말고 대표 fixture로 검증한다.
- `진행 중`(`ongoing`), `예정`(`upcoming`), `종료 · 중단`(`completedOrPaused`) 분류 규칙을 parser/mapper 테스트에서 고정한다.
- Event Detail의 기본 정보, Matches, News, 통계는 DOM 경계가 다를 수 있으므로 parser 내부에서 책임을 분리한다.
- selector, DOM 보정, slug는 server-internal 세부사항이다. 앱 식별과 내비게이션은 안정적인 Event ID를 기준으로 한다.
- 대표 fixture에는 진행 중, 예정, 종료, 중단 Event와 일부 섹션이 없는 Event를 포함한다.

## 수용 기준

- [x] Event List가 `All` 첫 페이지의 Event를 `진행 중`, `예정`, `종료 · 중단`으로 구분해 표시한다.
- [x] 하단 `Events` 탭의 Event List row에서 Event Detail에 진입할 수 있다.
- [x] Matches의 Event 참조에서 Event Detail에 진입할 수 있다.
- [x] Search의 Event 결과에서 Event Detail에 진입할 수 있다.
- [x] Team Detail과 Player Detail에는 Event 직접 이동 요소가 없다.
- [x] Event Detail이 `Matches`, `News`, `Stats` 탭을 제공하고 `Matches`가 기본이며 탭별 상태·스크롤을 보존한다.
- [x] Event Stats가 `No stats available`을 반환하면 정상 empty state를 표시한다.
- [x] Event Stats의 network 또는 parsing 실패는 empty와 구분된 error state와 재시도를 표시한다.
- [x] Event Detail의 Match card는 `matches.items[].event.series`를 `stage` UI 문맥으로 표시하고, 값이 없으면 생략한다. Team ID 부재 시 Team cell은 비클릭이며 card 전체가 Match Detail로 이동한다.
- [x] Event Detail의 News full-row가 News Detail로 이동한다.
- [x] Stats는 Rounds/Rating/ACS/K-D/ADR/KAST 순서의 독립 table이며, Player identity 고정 cell만 Player Detail로 이동하고 teamAbbreviation은 보조 표기이며 Team Detail 이동은 없다.
- [x] Event Detail 기본 정보 요청 실패는 전체 Initial Error+Retry로, Matches/News/Stats 요청 실패는 Event identity와 성공 탭을 보존한 tab-local Error+Retry로 표시한다.
- [x] loading, 전체 empty, 탭별 empty, tab-local error가 정상 콘텐츠와 시각·의미적으로 구분된다. stale 표시는 실제 stale 정책이 도입될 때 추가한다.
- [x] 누락된 선택 데이터를 `0`, 빈 문자열 또는 추정 값으로 위장하지 않는다.
- [x] 서버 parser fixture가 Event 상태 분류와 Detail 섹션 추출을 검증한다.
- [x] 서버 오류에 raw HTML, selector, 원본 예외 또는 민감한 내부 정보가 포함되지 않는다.
- [x] 뒤로 가기 시 직전 화면의 탐색 상태가 보존된다.
