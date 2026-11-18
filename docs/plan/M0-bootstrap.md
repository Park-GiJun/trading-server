# M0. 저장소 골격 · 부트스트랩

> 상태: In Progress · 작성: 2026-11-18 · 관련: [ADR-0001](../adr/0001-inherit-reserve-server-skeleton.md) · [ADR-0002](../adr/0002-discovery-and-config-server.md). 선행: 없음

## 목표

**reserve-server에서 골격을 승계해 빈 서비스가 홈서버에서 뜨고, gateway 라우팅과 DB · 토픽 생성 스크립트가 동작한다. 그 사이에 F001(핵심 루프 설계)을 쓴다.**
도메인 코드는 M1부터다. M0은 "구조와 배선", 그리고 설계 문서다.

## 완료 기준 (DoD)

- [x] `build-logic` · `gradle/libs.versions.toml` · `libs/{kernel,shared,contracts}`가 이식돼 빌드된다.
- [ ] `config-server` · `discovery-server`가 뜨고, gateway와 빈 서비스 6개(`user` · `account` · `order` · `engine` · `stock` · `bot`)가 설정을 받아 Eureka에 등록되고 자기 DB에 붙어 기동한다 (도메인 로직 없이 health만).
- [ ] gateway가 Eureka 이름(`lb://<svc>-service`)으로 각 서비스에 라우팅한다. JWT를 검증하고 `X-User-*`를 주입한다.
- [x] 홈서버에 DB 5개와 롤 `trading_app`이 있고 `V1__init.sql`이 적용돼 있다.
- [ ] `docs/design/F001`이 있다: 서비스 경계, 데이터 소유, 이벤트 계약, 정합성 불변식, 마일스톤.
- [ ] 배포: Jenkins 잡과 Secret file로 홈서버에 올라가고, trace 한 줄이 Tempo에 보인다.

## 단계 파일

| # | 파일 | 내용 | 선행 |
|---|---|---|---|
| 01 | [M0/01-skeleton.md](M0/01-skeleton.md) | 골격 이식, config · discovery 서버, 빈 서비스, gateway, DB · 토픽 스크립트, 배포 | 없음 |

## 먼저 정할 설계 (코드보다 문서)

| # | 항목 | 어디에 | 막는 단계 |
|---|---|---|---|
| 1 | 핵심 루프: 무엇을 거래하는지(종목의 출처), 주문 종류, 가격을 봇끼리의 체결만으로 만들지 실제 시세를 기준값으로 받을지. 체결은 매칭 엔진(`engine-service`)이 한다 | F001 | M1 |
| 2 | 서비스 여섯의 경계와 데이터 소유, 이벤트 계약. 주문 → 대금 묶기 → 체결 → 정산의 흐름. `engine`이 DB에 무엇을 남기는지 | F001 | M1, 01의 gateway 라우트 |
| 3 | 토큰 서명 방식. 발급은 `user-service`, 검증은 gateway | F001, ADR | 01의 gateway JWT |
| 4 | 가격 · 평균 단가의 값 표현 (정수 원 단위로 충분한지) | F001 | M1 |
| 5 | 봇(시장 참여자 시뮬레이터). **넣는 것은 확정이다.** 모듈은 `bot-service`다. 정할 것: 주문을 어떤 길로 넣는지(사용자와 같은 gateway API인지), 봇 계좌 · 자금의 출처, 전략과 속도 조절 | F001 | M1 |

결정이 나면 표의 문서를 먼저 고치고 이 표에서 지운다.

## M0에서 하지 않는 것

- 계좌 · 주문 · 체결 · 시세의 도메인 코드 — M1부터
- 콘솔(프런트엔드)
