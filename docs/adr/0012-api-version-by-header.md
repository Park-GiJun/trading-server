# ADR-0012. API 버전은 요청 헤더 `X-API-Version`으로 받고 경로에 넣지 않는다

- 상태: Accepted · 2026-11-25
- 관련: [F001 §6](../design/F001-core-trading-loop.md), [ADR-0004](0004-jwt-es256-gateway-verification.md), [ADR-0009](0009-client-platform-layers.md), [ADR-0011](0011-gateway-is-not-a-bff.md)

## 맥락
- 진입점 API(F001 §6)는 사람의 콘솔과 봇이 같이 쓴다 (F001 §8.4). 응답 모양을 바꿔야 할 때 기존 클라이언트를 깨지 않고 새 모양을 함께 낼 방법이 필요하다.
- Spring Framework 7은 API 버전을 프레임워크가 고른다. 매핑에 `@RequestMapping(version = "1")`처럼 버전을 달고, 요청에서 버전을 꺼내는 방법(헤더 · 쿼리 · 경로 · 미디어 타입 파라미터)은 `ApiVersionStrategy` 하나로 정한다. Boot는 이를 `spring.webflux.apiversion.*`로 설정한다.
- 매핑에 `version`을 달았는데 버전 전략이 없으면 앱이 기동 때 실패한다.
- gateway 라우트(`config-repo/api-gateway.yml`)와 클라이언트 경로(`client/contract`의 `ApiPaths`)는 `/api/orders`처럼 버전 없는 경로를 쓴다.
- Spring Cloud Gateway 5.0(`GatewayAutoConfiguration$GatewayWebFluxApiVersionConfig`)은 같은 `spring.webflux.apiversion.use.*`가 있으면 gateway 자신에게도 버전 처리를 켠다. 버전을 필수로 하지 않고 모든 버전을 허용하지만, 요청마다 헤더를 꺼내 버전으로 해석한다.

## 결정
- **API 버전은 요청 헤더 `X-API-Version`으로 받는다.** 값은 정수 하나(`1`, `2` …)다.
- **헤더가 없으면 버전 `1`로 본다.** 버전 헤더는 필수가 아니다. 지금 클라이언트는 헤더 없이 보내도 된다.
- **경로에 버전을 넣지 않는다.** 경로는 자원을 가리키고(`/api/orders`), gateway 라우트와 `ApiPaths`는 버전과 상관없이 하나다.
- **버전은 매핑의 `version` 속성으로 고른다.** WebAdapter의 매핑은 `version = "1"`처럼 버전을 단다. 같은 경로의 새 모양은 `version = "2"` 매핑을 따로 두고, 요청을 받아 커맨드로 바꾸는 일만 다르게 한다. 핸들러 · UseCase는 버전을 모른다.
- **지원하는 버전은 설정에 적는다.** 적지 않은 버전이 오면 400 `BAD_REQUEST`다 (F001 §6의 프레임워크 오류 규칙).
- **버전 설정은 진입점 API가 있는 서비스에만 둔다.** `config-repo/<svc>-service.yml`의 `spring.webflux.apiversion`에 `use.header: X-API-Version`, `default: 1`, `supported: 1`. 지금은 `user` · `account` · `order` · `stock`이다. 진입점 API가 생기는 서비스는 같은 블록을 더한다.
  - 공통 `config-repo/application.yml`에 두지 않는 것은 gateway도 그 파일을 읽기 때문이다. 두면 gateway도 위의 버전 처리를 켜서 요청마다 헤더를 해석한다. 버전을 고르는 일이 서비스와 gateway 두 곳에 생기고, 해석하지 못하는 값은 서비스에 닿기 전에 gateway에서 걸릴 수 있다.
  - `config-server`와 `discovery-server`는 서블릿 앱이고 Config Server에서 설정을 받지 않으므로 이 설정과 상관없다.
- **gateway는 버전을 해석하지 않고 헤더를 그대로 넘긴다.** gateway의 라우트는 `Path`만 보고, 전역 필터(`UserIdentityHeaderFilter`)는 `X-User-*`만 지우거나 덮어쓴다. `X-API-Version`은 손대지 않고 서비스에 전달된다. 라우트를 버전으로 나누는 `Version` 술어는 쓰지 않는다.

## 대안
- **경로에 버전을 넣는다 (`/api/v1/orders`)**: 눈에 잘 보이고 브라우저 · 로그에서 바로 구별된다. 대신 버전을 올릴 때마다 gateway 라우트와 `ApiPaths`가 버전 수만큼 늘고, 한 자원의 주소가 버전마다 달라진다. 경로 일부만 바뀐 API도 클라이언트가 모든 경로를 바꿔야 한다.
- **쿼리 파라미터로 받는다 (`?version=1`)**: 설정은 헤더와 같다. 대신 목록 조회의 쿼리(`status`, `symbol`, `cursor`)와 섞이고, 커서 링크 · 캐시 키에 버전이 따라붙는다. 본문 없는 요청과 있는 요청에서 버전 위치가 달라 보인다.
- **미디어 타입 파라미터로 받는다 (`Accept: application/json;v=1`)**: HTTP의 내용 협상에 맞는다. 대신 클라이언트(`client/core`의 HTTP 어댑터)와 봇이 `Accept`를 매번 조립해야 하고, 실수했을 때 406과 버전 오류가 섞인다.
- **헤더로 받는다 (채택)**: 경로 · 라우트 · 쿼리가 버전과 무관하다. 대신 요청만 보고는 버전이 보이지 않는다. 그래서 헤더가 없을 때의 기본값을 `1`로 못 박는다.

## 결과
- WebAdapter는 매핑마다 `version`을 단다. 버전 설정이 없는 서비스에 `version`을 달면 기동이 실패하므로, 진입점 API를 여는 서비스는 버전 설정부터 더한다.
- 버전을 올릴 때는 `supported`에 새 값을 더하고 새 매핑을 둔다. 옛 버전을 내릴 때는 `supported`에서 빼고, 그 버전을 보내는 클라이언트는 400을 받는다.
- 헤더 없는 요청이 늘 `1`로 가므로, 기본 버전을 바꾸는 일은 기존 클라이언트를 깨는 변경이다. 기본값은 옛 버전을 내릴 때만 옮긴다.
- 로그 · trace에서 버전을 보려면 헤더를 따로 남겨야 한다. 지금은 남기지 않는다.

## 되돌리는 조건
- 버전마다 다른 서비스나 다른 배포로 라우팅해야 할 때 (gateway의 `Version` 술어나 경로 버전을 다시 본다)
- 헤더를 바꾸거나 지우는 프록시 · CDN을 진입점 앞에 두게 될 때
