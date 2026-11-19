---
description: 계획(docs/plan) · 설계(docs/design, docs/adr) · 현재 코드를 읽고, 사용자가 다음에 쓸 코드를 파일 · 시그니처 단위로 짚어 준다 (읽기 전용)
argument-hint: [범위] (선택. 예: account-service, M0/01 gateway — 없으면 진행 중인 단계에서 고른다)
allowed-tools: Read, Bash, Glob, Grep
---

# /next-code — 다음에 쓸 코드 짚기

`/next-step`이 "무슨 작업을 할지"를 고른다면, 이 명령은 **"그 작업에서 지금 어떤 파일에 무엇을 쓸지"** 를 구체적으로 짚는다.
**읽기 전용**이다. 코드는 사용자가 쓴다 (CLAUDE.md "누가 무엇을 만드는가"). 파일을 만들거나 고치지 않고, 구현 본문을 대신 쓰지 않는다. 시그니처 · 표 정의 · 계약 수준의 짧은 스니펫까지만 보여 준다.

## 입력

- 범위: **`$ARGUMENTS`** (선택). 주면 그 모듈 · 단계 안에서만 고른다. 없으면 진행 중인 단계에서 고른다.

## 절차

### 1. 지금 무엇을 하는 중인지 (병렬로 실행)
- `git status --short`, `git diff --stat`, `git log --oneline -15`: 커밋 안 된 변경이 있으면 **그 작업을 이어 쓰는 것**이 1순위다. 바뀐 파일을 읽는다.
- `docs/plan/`에서 진행 중인 마일스톤과 단계 파일(`docs/plan/M<n>/<NN>-<slug>.md`)의 `- [ ]` 항목을 줄 번호와 함께 뽑는다 (`grep -n "\[ \]"`).
- 범위가 주어졌으면 그 모듈의 현재 패키지 트리(`find services/<svc>/src -name "*.kt"`)를 본다.

### 2. 쓸 수 있는 상태인지 확인
- 고른 항목이 기대는 설계(`docs/design/F00N-…`, `docs/adr/`)를 찾는다. **설계가 없거나 "미정"이면 코드를 짚지 않는다.** 무엇이 먼저 문서로 정해져야 하는지와 그 문서 자리만 알린다 (CLAUDE.md "코드보다 문서 먼저"). F001이 아직 없으면 도메인 코드는 전부 여기에 걸린다.
- 이름을 지어야 하면 F001 용어집을 먼저 본다. 용어집에 없으면 "용어집에 먼저 추가"라고 적는다.
- 토픽 · 페이로드가 필요하면 `libs/contracts`의 `TradingTopics`에 계약이 있는지 본다. 없으면 계약이 먼저다.
- 표가 필요하면 `infra/db/<svc>/V*.sql`에 마이그레이션이 있는지 본다. 없으면 마이그레이션이 먼저다.

### 3. 다음 코드 단위 고르기
하나만 고른다. 안쪽에서 바깥쪽 순서를 따른다.

1. `libs/contracts` 계약 · `infra/db` 마이그레이션 (다른 코드를 막는 것)
2. `domain/<aggregate>/` — 모델(`<Name>Model`), vo, enums, 순수 계산 함수, 예외(`DomainException` 카테고리)
3. `application/` — `port/inbound/<Agg>CommandUseCases.kt`(1 UseCase = 1 메서드), `port/outbound/...`(접미사 `Persistence` · `Message` · `Cache` · `Client`), `handler/`
4. `infrastructure/adapter/outbound/` — `<Agg>Table`(+ `toModel` · `assign`), 포트 어댑터
5. `infrastructure/adapter/inbound/` — `<Name>WebAdapter` + dto(`from()` · `toCommand()`), Kafka 리스너
6. 테스트 — `<Agg>TableTest`(embedded-postgres 왕복), 도메인 단위 테스트, Konsist

### 4. 보고 (한국어, 짧게)

```
**지금 위치**: <마일스톤/단계> — <이어 쓰는 작업 또는 고른 항목> (<plan 파일:줄>)

**먼저 막힌 것** (있을 때만)
- <F001 §… 미정 / 계약 없음 / 마이그레이션 없음> → <어느 문서 · 파일에 먼저>

**다음에 쓸 코드**: `<파일 경로>`
- 무엇: <타입 · 함수 이름과 역할 한 줄씩>
- 시그니처: (짧은 스니펫. 본문 없이, 주석 없이)
- 지킬 규칙: <이 파일에 걸리는 CLAUDE.md 규칙 2~4개 — 예: suspend, TransactionPort.write { }, Long 원 단위, Clock 주입, AckMode.MANUAL>
- 근거 문서: <F001 §…, ADR-000N>
- 끝난 기준: <어떤 테스트가 통과하면 다음으로 넘어가는지>

**그 다음 파일**: <1~2개, 경로와 한 줄씩>
```

마지막에 "다 쓰면 리뷰할까요?"처럼 Claude가 도울 수 있는 다음 행동을 **하나만** 제안한다.

## 하지 않는 것
- 파일 생성 · 수정, 구현 본문 작성, plan 체크박스 수정, 커밋
- 설계가 비어 있는데 코드를 짚는 것 (추측으로 경계 · 계약을 정하지 않는다)
- 후보를 길게 나열하는 것. 다음 파일은 하나, 그 다음 후보는 두 개까지만
