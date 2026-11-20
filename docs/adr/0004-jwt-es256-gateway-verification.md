# ADR-0004. 접근 토큰은 user-service가 ES256으로 서명하고 gateway가 공개키로 검증한다

- 상태: Accepted · 2026-11-19
- 관련: [F001 §6 · §8.4](../design/F001-core-trading-loop.md), `CLAUDE.md` "인증 (gateway)", M0 설계 3

## 맥락
- 토큰 발급은 `user-service`, 검증은 gateway 한 곳이다. 두 프로세스가 서명 키를 어떻게 나눌지 정해야 한다.
- 봇도 같은 경로로 로그인한다. 토큰 검증이 요청마다 일어나므로 gateway가 검증을 위해 다른 서비스를 부르면 안 된다.
- 시크릿은 env로만 받고 fallback을 두지 않는다.

## 결정
- **서명은 ES256(ECDSA P-256)이다.** 개인키는 `user-service`만 env `JWT_PRIVATE_KEY`(PKCS#8 PEM)로 갖는다. gateway는 공개키를 env `JWT_PUBLIC_KEY`(X.509 PEM)로 갖는다.
- **gateway는 런타임에 `user-service`를 부르지 않는다.** JWKS 엔드포인트를 두지 않는다. 키는 배포 때 Secret file로 넣는다.
- 클레임: `iss = trading-user`, `sub = userId`, `iat`, `exp`, `jti`. 역할 클레임은 두지 않는다 (사람과 봇을 구분하지 않는다, F001 §4-5).
- **접근 토큰 수명은 30분**, 갱신 토큰은 두지 않는다. 만료되면 다시 로그인한다.
- gateway는 서명 · `iss` · `exp`(허용 오차 30초)를 검증하고 `X-User-Id = sub`를 넣는다. 클라이언트가 보낸 `X-User-*`는 항상 지운다. 인증 없이 통과하는 경로는 `POST /api/auth/signup` · `POST /api/auth/login` · `GET /api/stocks/**`뿐이다.
- **gateway가 받는 공개키는 env `JWT_PUBLIC_KEY` 하나다.** 헤더 `kid`는 넣지 않는다. 키를 바꿀 때는 키 한 쌍을 새로 만들어 `user-service`와 gateway를 함께 다시 배포한다.

## 대안
- **HS256(공유 비밀)**: 단순하지만 검증하는 쪽(gateway)도 서명할 수 있는 키를 갖는다. gateway가 뚫리면 토큰을 만들 수 있다.
- **RS256**: ES256과 같은 성질이고 키와 서명이 더 크다. 차이가 없으면 작은 쪽을 고른다.
- **여러 공개키(`kid` + `JWT_PUBLIC_KEYS`)**: 키를 바꾸는 동안 옛 토큰도 통과시킬 수 있다. 사용자가 다시 로그인하면 되는 30분짜리 토큰에는 키를 고르는 코드가 과하다. 무중단 교체가 필요해지면 새 ADR로 넣는다.
- **JWKS 엔드포인트(gateway가 `lb://user-service`에서 공개키를 받는다)**: 키 교체가 쉬워지지만 gateway 기동과 키 갱신이 `user-service`에 기댄다. 서비스 하나짜리 발급자에게는 과하다.
- **불투명 토큰 + 세션 저장소**: 즉시 폐기가 되지만 Redis가 필요하고(아직 안 쓴다) 요청마다 조회가 생긴다.

## 결과
- 토큰을 즉시 폐기할 수 없다. 정지된 회원도 토큰 만료(최대 30분)까지는 요청이 통과한다. 서비스가 회원 상태를 이벤트로 받아 막는 일은 필요해지면 따로 정한다.
- 키를 바꾸면 그 전에 발급한 토큰이 모두 무효가 된다. 로그인한 사용자와 봇은 다시 로그인해야 한다.
- 키 한 쌍을 만들어 `deploy/.env`(미추적)와 Jenkins Secret file에 넣는 단계가 M1 배포에 더해진다.
- gateway에 Spring Security(WebFlux) 리소스 서버를 들인다. 서비스에는 들이지 않는다.
