# M4-01. 더미 거래소 콘솔

> 근거: [ADR-0008](../../adr/0008-console-frontend-kmp-compose-html.md) · [F001 §2 · §6 · §8.2 · §8.3](../../design/F001-core-trading-loop.md) · `frontend/README.md`. 선행: 없음.
> 끝나면: 백엔드 없이 콘솔의 모든 화면을 눌러 볼 수 있고, 개발 서버와 컨테이너로 띄울 수 있다.
> 순서: 골격(1) → 공통 로직(2) → 화면(3~6) → 확인(7) → 다듬기(8~13) → 배포(14·15).

## 현황 (2026-11-22, Claude · 사용자 위임)

- 브랜치 `wt-console-frontend`, 워크트리 `~/.herdr/worktrees/trading-server/wt-console-frontend`.
- `frontend/` 에서 `./gradlew jsNodeTest jsBrowserDistribution` 통과. 테스트 26개(`DemoExchangeTest` 12 · `DemoSnapshotTest` 7 · `FormatTest` 7).
- 1~16 단계가 끝났다. 콘솔은 `https://sub.gijun.net` 에 올라가 있다. 남은 것은 17(Jenkins 경로 확인)이다.
- 개발 서버(`jsBrowserDevelopmentRun`, 19530)와 배포 번들(임시 정적 서버, SPA fallback) 둘 다 헤드리스 크롬(CDP)으로 확인했다: 다섯 화면의 직접 주소 · 새로고침, 매수 · 매도의 대기와 즉시 체결, 일부 체결 뒤 취소, 잔고 부족 때 폼 잠금, 가입, 로그아웃 뒤 보호 화면, 모바일 주문 시트, 키보드만으로 로그인 → 주문 → 취소, 새로고침 뒤 주문 · 잔고 유지. 콘솔 오류 0건. 라이트 · 다크, 1440px · 1024px · 390px 에서 가로 넘침 없음.
- **확인하지 않은 것**: 실제 스크린 리더(NVDA · VoiceOver)로 읽히는 순서와 문구(역할 · 이름 · `aria-live` 속성만 확인했다), 실제 휴대폰의 터치와 화면 키보드가 올라왔을 때의 주문 시트, 크롬 밖의 브라우저(Firefox · Safari), 명암비 측정. 모바일 주문 시트는 초점을 가두지 않는다. 확인창의 첫 초점이 "주문 취소" 버튼에 가는 것은 디자인 시스템의 동작이다.

## 단계

- [x] 1. 골격: 독립 Gradle 빌드(`kotlin("multiplatform")` 2.3.0 · Compose 1.10.0), `index.html`, 디자인 시스템 0.3.0 생성물(`ds/` · `fonts/`), 개발 서버 포트 19530
- [x] 2. `commonMain`: 모델, `OrderRules`, `Format`, `Route` · `MenuItem`, `TradingApi`, `DemoExchange` · `DemoListings` + 테스트
- [x] 3. 셸과 공통 부품: `Shell`(사이드바 · 모바일 상단 바 · 테마 전환), `DsGrid`, `Button`, `Segmented`, `StateBlock`, `LoadView`, `toast` · `confirm`
- [x] 4. 종목 목록(`/`) · 종목 상세(`/stocks/{symbol}`): 시세 줄, 1분 캔들(SVG), 체결, 호가(줄을 누르면 가격 입력), 주문 폼, 이 종목의 미체결 주문
- [x] 5. 주문 내역(`/orders`): 상태 필터, 취소(확인창)
- [x] 6. 계좌(`/account`): 자산 요약, 보유 종목(평균 단가 · 평가 손익), 원장. 로그인(`/login`): 로그인 · 가입(더미)
- [x] 7. 확인: 빌드 · 테스트, 헤드리스 크롬으로 주문 흐름과 화면 캡처
- [x] 8. 개발 서버 확인: `./gradlew jsBrowserDevelopmentRun` 이 19530 에서 뜨고 `/stocks/MOON` 을 새로고침해도 화면이 나오는지(`historyApiFallback`). 안 되면 `webpack.config.d/devServer.js` 를 고친다
- [x] 9. 화면에서 확인하지 않은 흐름: 매도 주문(대기 · 체결), 일부 체결 뒤 취소, 잔고 부족 거절, 가입 탭, 로그아웃 뒤 보호 화면. 헤드리스 크롬(CDP)으로 눌러 보고 어긋난 것을 고친다
- [x] 9-1. 배치 개편(사용자 요청, 토스증권 참고): 사이드바 → 상단 바, 종목 목록 → 순위형 줄, 종목 화면 → 큰 현재가 + 차트 · 호가 · 주문 3단, 호가 3열(매도 잔량 · 가격 · 매수 잔량), 계좌 요약, 밀도 compact 해제
- [x] 10. 모바일(768px 이하) 종목 상세: 주문 폼이 차트 · 체결 · 호가 아래 맨 끝에 온다. 시세 줄 바로 아래로 올리거나 화면 아래 고정 버튼으로 연다. 고른 방식을 ADR-0008 "결과"에 한 줄 적는다
- [x] 11. `<ds-grid>` 가 1초마다 `rows` 를 새로 받는다. 열 정렬 · 스크롤 위치 · 열 폭이 그때마다 풀리는지 확인하고, 풀리면 값이 바뀐 때만 넣거나 폴링과 그리드 갱신을 나눈다
- [x] 12. 접근성: 키보드만으로 주문 → 취소가 되는지, 초점 고리가 보이는지, 토스트 · 오류가 읽히는지(`role`), 상승 · 하락을 색만으로 구분하지 않는지(부호는 있다. 호가 줄은 색뿐이다)
- [x] 13. 더미 상태 보존: 새로고침하면 주문 · 잔고가 사라진다. `localStorage` 에 남길지 정하고(남기면 seed · 시각 · 주문 · 계좌), 남기지 않으면 사이드바 안내 문구를 그대로 둔다
- [x] 14. 배포 구성: `frontend/Dockerfile`(Gradle 빌드 → nginx) · `nginx.conf`(SPA fallback, `ds` · `fonts` 캐시) · `.dockerignore`. `../reserve-server/frontend` 를 따른다. `deploy/docker-compose.yml` 에 `console`(`127.0.0.1:19530:80`, 64m) 을 넣었다. 로컬 Docker 로 이미지를 빌드하고 띄워 응답을 확인했다
- [x] 15. Jenkins: `Jenkinsfile` 의 `SERVICE` 선택지에 `console` 을 더했다
- [x] 15-1. 종목 대표 이미지: FLUX 로 10장을 만들어 `resources/listings/<SYMBOL>.webp`(256px)로 넣고 `Avatar` 가 보여 준다. `Listing.imagePath`, `infra/db/stock/V3__listing_image.sql`(`listing.image_path`), F001 §5.5
- [x] 16. 홈서버에 올렸다 (2026-11-22, Claude · 사용자 위임): master `fe2a58b` 의 `frontend/` · `deploy/` 를 홈서버 `~/deploy-src/trading-server` 로 보내 compose 프로젝트 `trading` 의 `console` 만 빌드 · 기동했다(Jenkins 는 로그인 정보가 없어 쓰지 않았다). `deploy/nginx/sub.gijun.net.conf` 를 적용해 `https://sub.gijun.net` 이 19530 을 가리킨다. 앞 설정은 `/etc/nginx/sites-available/sub.gijun.net.bak-reserve-19430` 에 있다. 공개 주소에서 종목 목록 · 그림 10장 · 주문 · 새로고침 뒤 주문 유지, 콘솔 오류 0건을 확인했다
- [x] 16-1. 주소를 넘겨준 reserve-server 를 내렸다 (2026-11-22, 사용자 지시): compose 프로젝트 `reserve` 의 컨테이너 3개(`reserve-console` · `reserve-api-gateway` · `reserve-catalog-service`)와 `reserve-net`. 이미지와 DB 는 남겼다
- [ ] 17. Jenkins 잡 `trading-server` 를 `SERVICE=console` 로 한 번 돌려 Jenkins 경로로도 같은 컨테이너가 올라오는지 본다.

## 확인 기준

- `frontend/` 에서 `./gradlew jsNodeTest jsBrowserDistribution` 통과
- 개발 서버와 배포 번들 둘 다에서 다섯 화면이 뜨고, 주소를 직접 쳐도(새로고침) 같은 화면이 나온다
- 주문 → 체결 → 취소 뒤: 묶인 현금 = 미체결 매수의 `가격 × 미체결 수량` 합, 계좌 화면의 총 자산 = 현금 + 평가 금액
- 브라우저 콘솔 오류 0건
- `styles.css` 에 hex · rgb 와 토큰 밖 색이 없다. `.kt` 에 주석이 없다
- 라이트 · 다크, 1440px · 390px 에서 가로 넘침이 없다
