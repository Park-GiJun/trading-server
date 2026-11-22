# M0. 저장소 골격 · 부트스트랩

> 상태: Done · 작성: 2026-11-18 · 관련: [ADR-0001](../adr/0001-inherit-reserve-server-skeleton.md) · [ADR-0002](../adr/0002-discovery-and-config-server.md). 선행: 없음

## 목표

**reserve-server에서 골격을 승계해 빈 서비스가 홈서버에서 뜨고, gateway 라우팅과 DB · 토픽 생성 스크립트가 동작한다. 그 사이에 F001(핵심 루프 설계)을 쓴다.**
도메인 코드는 M1부터다. M0은 "구조와 배선", 그리고 설계 문서다.

## 완료 기준 (DoD)

- [x] `build-logic` · `gradle/libs.versions.toml` · `libs/{kernel,shared,contracts}`가 이식돼 빌드된다.
- [x] `config-server` · `discovery-server`가 뜨고, gateway와 빈 서비스 6개(`user` · `account` · `order` · `engine` · `stock` · `bot`)가 설정을 받아 Eureka에 등록되고 자기 DB에 붙어 기동한다 (도메인 로직 없이 health만).
- [x] gateway가 Eureka 이름(`lb://<svc>-service`)으로 각 서비스에 라우팅한다. JWT를 검증하고 `X-User-*`를 주입한다.
- [x] 홈서버에 DB 5개와 롤 `trading_app`이 있고 `V1__init.sql`이 적용돼 있다.
- [x] `docs/design/F001`이 있다: 서비스 경계, 데이터 소유, 이벤트 계약, 정합성 불변식, 마일스톤.
- [x] 배포: Jenkins 잡과 Secret file로 홈서버에 올라가고, trace 한 줄이 Tempo에 보인다.

## 단계 파일

| # | 파일 | 내용 | 선행 |
|---|---|---|---|
| 01 | [M0/01-skeleton.md](M0/01-skeleton.md) | 골격 이식, config · discovery 서버, 빈 서비스, gateway, DB · 토픽 스크립트, 배포 | 없음 |

## 먼저 정할 설계 (코드보다 문서)

[F001](../design/F001-core-trading-loop.md) · ADR-0003 · ADR-0005가 Accepted다 (2026-11-22). F001 §12에 남은 미결은 막는 마일스톤의 계획 파일에서 다룬다 ([M1](M1-core-loop.md)).

| # | 항목 | 어디에 | 막는 단계 |
|---|---|---|---|
| - | 없음 | - | - |

## M0에서 하지 않는 것

- 계좌 · 주문 · 체결 · 시세의 도메인 코드 — M1부터
- 콘솔(프런트엔드)
