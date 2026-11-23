# M4-01. 더미 거래소 콘솔

> 근거: [ADR-0008](../../adr/0008-console-frontend-kmp-compose-html.md) · [F001 §2 · §6 · §8.2 · §8.3](../../design/F001-core-trading-loop.md) · [ADR-0009](../../adr/0009-client-platform-layers.md) · `client/README.md`. 선행: 없음.
> 끝나면: 백엔드 없이 콘솔의 모든 화면을 눌러 볼 수 있고, 개발 서버와 컨테이너로 띄울 수 있다.
> 순서: 골격(1) → 공통 로직(2) → 화면(3~6) → 확인(7) → 다듬기(8~13) → 배포(14~17) → 다듬기(18~20) → 사이드바 · 아이콘 · 종목 50개(21~23) → 배포(24 · 25) → 계층 나누기(26).

## 현황 (2026-11-22, Claude · 사용자 위임)

- 브랜치 `wt-console-next`, 워크트리 `~/.herdr/worktrees/trading-server/wt-console-next`. 1~16 단계는 `wt-console-frontend` 에서 했고 master 에 들어갔다.
- `frontend/` 에서 `./gradlew jsNodeTest jsBrowserDistribution` 통과. 테스트 35개(`DemoExchangeTest` 12 · `DemoSnapshotTest` 7 · `FormatTest` 7 · `SymbolListTest` 4 · `PortfolioTest` 3 · `DemoListingsTest` 2).
- 1~16 · 18~25 단계가 끝났다. 남은 것은 17(Jenkins 경로 확인)이다. `https://sub.gijun.net` 에는 master `f5501e4` 의 빌드(사이드바, 종목 50개)가 떠 있다.
- 개발 서버(`jsBrowserDevelopmentRun`, 19530)와 배포 번들(임시 정적 서버, SPA fallback) 둘 다 헤드리스 크롬(CDP)으로 확인했다: 다섯 화면의 직접 주소 · 새로고침, 매수 · 매도의 대기와 즉시 체결, 일부 체결 뒤 취소, 잔고 부족 때 폼 잠금, 가입, 로그아웃 뒤 보호 화면, 모바일 주문 시트, 키보드만으로 로그인 → 주문 → 취소, 새로고침 뒤 주문 · 잔고 유지. 콘솔 오류 0건. 라이트 · 다크, 1440px · 1024px · 390px 에서 가로 넘침 없음.
- 배포 번들을 Playwright 의 Chromium 159 · Firefox 159 · WebKit 27.2(모두 Windows 헤드리스)로 확인했다: 다섯 화면 로드, 콘솔 오류 0건, 1440px · 1024px · 390px 가로 넘침 없음, 종목 50줄과 그림 50장 · 아이콘 4개 응답, 주문 → 미체결 배지 → 취소, 별표 → 사이드바 관심 종목 → 관심 종목만 보기, 등락 필터 · 현재가 정렬, 사이드바 종목 찾기(Enter 로 이동) · 최근 본 종목, 390px 의 주문 시트와 사이드바 서랍(초점 가두기 · 초점 복귀 · 배경 스크롤 잠금 · 메뉴를 고르면 닫힘), 라이트 · 다크의 글자 명암비(WCAG AA: 4.5, 큰 글자 3). 세 브라우저의 결과가 같다.
- 종목이 50개가 된 뒤: 시작 주식의 평가 금액이 약 1억 5,500만 원이다(종목마다 100주, 현금 시드는 1,000만 원 그대로). 크로미움에서 종목 목록 · 계좌 화면을 6초씩 보는 동안 50ms 를 넘는 작업(long task)은 0건이었다. 계좌 화면의 보유 종목 표는 높이를 고정해 안에서 스크롤한다.
- **확인하지 않은 것**: 실제 스크린 리더(NVDA · VoiceOver)로 읽히는 순서와 문구(역할 · 이름 · `aria-live` 속성만 확인했다), 실제 휴대폰의 터치와 화면 키보드가 올라왔을 때의 주문 시트, 실제 Safari(macOS · iOS). WebKit 은 Playwright 의 Windows 빌드로만 봤고, macOS Safari 는 기본 설정에서 Tab 이 버튼에 서지 않아 초점 순서가 다를 수 있다. 사이드바 종목 찾기의 한글 조합 중 Enter 는 코드로만 막았고 실제 한글 입력기로는 눌러 보지 않았다. 명암비는 글자만 쟀다: 화면에 떠 있는 글자와 줄 hover(종목 줄 · 그리드 줄 · 호가 줄 · 메뉴 · 사이드바 종목 줄)까지이고, 입력 칸의 placeholder, 비활성 글자, 아이콘 · 테두리 · 초점 고리(비텍스트 3:1), 토스트 · 확인창은 재지 않았다. 확인창의 첫 초점이 "주문 취소" 버튼에 가는 것은 디자인 시스템의 동작이다.
- **디자인 시스템에 알릴 것** (0.3.0, 라이트): `--ds-color-text-tertiary`(`#6f7379`)는 `--ds-color-bg-page`(`#f2f7fe`) 위에서 4.43:1, `--ds-color-bg-hover` · `--ds-color-bg-sunken`(`#ecf1f7`) 위에서 4.2:1 로 본문 글자 기준 4.5 에 못 미친다. `--ds-color-bg-surface` 위에서는 넘는다. 다크는 미달이 없다. 콘솔은 `ds/` 를 고치지 않고 그 자리의 글자를 `--ds-color-text-secondary` 로 바꿨다.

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
- [x] 18. 모바일 주문 시트의 초점 가두기: Tab · Shift+Tab 이 시트 안에서 돌고, 닫으면 연 요소(매수 · 매도 버튼, 호가 줄)로 초점이 돌아가고, 열려 있는 동안 배경이 스크롤되지 않는다(`html.is-sheet-open`). 세 브라우저에서 Tab 16번 · Shift+Tab 16번 동안 초점이 시트 밖으로 나가지 않았다
- [x] 19. 명암비 측정: 라이트에서 `--ds-color-text-tertiary` 가 페이지 배경(4.43:1)과 hover 배경(4.2:1) 위에 놓인 네 곳(`.shell-note` · `.stock-symbol` · `.rank-symbol` · `.cell-symbol`)이 미달이라 `--ds-color-text-secondary` 로 바꿨다. 바꾼 뒤 라이트 · 다크, 다섯 화면과 hover 에서 미달 0건
- [x] 20. 크롬 밖 브라우저: Playwright 의 Firefox 159 · WebKit 27.2 에서 다섯 화면, 주문 → 취소, 주문 시트, 명암비가 Chromium 과 같다. 콘솔 오류 0건, 가로 넘침 없음. 확인 스크립트는 저장소에 넣지 않았다
- [x] 21. 배치를 상단 바에서 사이드바로 바꿨다 (사용자 요청, ADR-0008): 종목 찾기, 주 메뉴와 미체결 주문 수, 내 자산 요약, 관심 종목(별표, `localStorage`), 최근 본 종목(5개), 로그인 상태 · 테마 전환. 768px 이하에서는 상단 바의 메뉴 버튼으로 여는 서랍이고 주문 시트와 같은 초점 가두기를 쓴다. 종목 목록에 현재가 정렬, 등락 필터, 관심 종목만 보기를 더했다. WebKit 은 Tab 이 링크에 서지 않아 "첫 요소에서 뒤로 가면 끝으로" 방식의 가두기가 뚫려서, Tab 을 직접 받아 다음 요소로 옮기는 방식으로 바꿨다. 목록 줄을 종목 코드로 묶어(`key`) 순서가 바뀌어도 그림과 초점이 종목을 따라간다
- [x] 22. 앱 아이콘을 콘솔 전용 그림으로 바꿨다: FLUX.2-klein 으로 후보 넷을 만들어 16 · 32px 로 줄여 밝은 · 회색 · 어두운 바탕에서 보고, 세 바탕 모두에서 막대 셋이 보이는 라벤더 바탕 안을 골랐다. `resources/icons/` 에 32 · 192 · 512px 와 apple-touch-icon, 지시문 `prompts.json`. `index.html` 의 link 와 사이드바 브랜드 마크가 쓴다. 디자인 시스템 공용 아이콘 `icon.png` 는 지웠다
- [x] 23. 가상 종목을 40개 더해 50개로 했다: `DemoListings`, 그림 40장(`listings/<SYMBOL>.webp`, 지시문은 `prompts.json`), `infra/db/stock/V4__more_listings.sql`, F001 §5.5. 호가 단위는 10원 23 · 50원 12 · 100원 5개이고 기준가는 1,070원~113,500원이다. 로컬 임시 PostgreSQL 16 에 V1~V4 를 한 트랜잭션씩 올려 50행 · 전부 `REGISTERED` · 그림 경로 50개를 확인했고, symbol · 이름 · 호가 단위 · 기준가가 `DemoListings` 와 같은지 대조했다. 저장본 버전을 2 로 올려 종목 10개 때의 저장본은 버린다
- [x] 24. 21~23 을 홈서버에 올렸다 (2026-11-22, Claude · 사용자 지시): PR #14 를 머지한 master `f5501e4` 의 `frontend/` · `deploy/` 를 홈서버 `~/deploy-src/trading-server` 에 새로 풀고(앞 폴더는 `trading-server.prev-20261122-214754` 로 남겼다) compose 프로젝트 `trading` 의 `console` 만 빌드 · 기동했다(`--no-deps`, `APP_VERSION=f5501e4`). `deploy/docker-compose.yml` 이 `DB_USERNAME` 등을 필수로 읽어, `console` 은 쓰지 않는 그 값들을 자리표시 값으로 채워 돌렸다. 서버에 env 파일을 두지 않았다. 다른 컨테이너 9개는 다시 만들지 않았다(2일째 그대로). 공개 주소에서 `version.txt` = `f5501e4`, 사이드바 배치, 종목 50줄, 그림 52/52 로드, 새 favicon 링크, 가로 넘침 없음, 콘솔 오류 0건을 Chromium 으로 확인했다. 공개 주소에서 주문은 눌러 보지 않았다(같은 빌드를 로컬에서 세 브라우저로 확인했다, 23)
- [x] 25. `infra/db/stock/V4__more_listings.sql` 을 홈서버 `trading_stock` 에 적용했다 (2026-11-22, Claude · 사용자 지시): `trading_app` 으로 한 트랜잭션(`psql -v ON_ERROR_STOP=1 -1`). 적용 전 10행(전부 `REGISTERED`, `image_path` 10행), 새 symbol 과 겹치는 행 0. 적용 뒤 50행 전부 `REGISTERED`, `image_path` 50행, 호가 단위에 어긋난 기준가 0행, symbol 50개가 `DemoListings` 와 같다. 적용한 때에는 홈서버의 `trading-stock-service` 가 상장 코드 이전 빌드라 종목이 전부 `REGISTERED` 였다. 같은 날 백엔드를 master `ca41cd4` 로 다시 올려 50종목이 `LISTED` 가 됐다 ([M1-03 현황](../M1/03-listing-account.md))

- [x] 26. `frontend/` 를 `client/` 로 바꾸고 계층으로 나눴다 (2026-11-23, 사용자 지시, [ADR-0009](../../adr/0009-client-platform-layers.md)): 독립 빌드 안에 `contract`(F001 의 API 경로 · 헤더 · 에러코드 · 와이어 enum · 거래 규칙 값) · `core`(모델 · 규칙 · 포맷 · 라우트 · 화면 문구 · `TradingApi` · `KeyValueStore` / `EpochClock` 포트 · 세션 / 관심 종목 / 최근 본 종목 / 테마 저장소 · `Load`) · `demo`(더미 거래소 · `DemoRuntime`) · `web`(콘솔). 공통 셋은 js · jvm 둘 다로 빌드한다. 패키지는 `com.gijun.trading.client.*`. 화면 코드의 계약 문자열(`"INVALID_ORDER"` · `"INSUFFICIENT_CASH"` 등)과 `localStorage` 직접 호출을 없앴다. F001 §6 에 `ORDER_NOT_FOUND` 를 적었다. 저장본 형식은 그대로라(버전 2) 배포된 브라우저의 상태가 남는다. `./gradlew allTests` 통과(플랫폼마다 53개: contract 4 · core 24 · demo 25), `:web:jsBrowserDistribution` 통과, Dockerfile 의 단계 순서를 로컬 폴더에서 따라 해 번들이 나오는 것을 확인했다(Docker 데몬이 꺼져 있어 이미지 빌드는 하지 않았다). 배포 번들을 Playwright Chromium(Windows 헤드리스)으로 확인했다: 다섯 화면, 보호 화면, 로그인 저장, 주문 → 새로고침 뒤 주문 유지, 관심 종목, 테마 전환, 없는 종목 · 없는 화면, 1024 · 390px 가로 넘침 없음, 콘솔 오류 0건. 홈서버에는 올리지 않았다

## 확인 기준

- `client/` 에서 `./gradlew allTests :web:jsBrowserDistribution` 통과
- 개발 서버와 배포 번들 둘 다에서 다섯 화면이 뜨고, 주소를 직접 쳐도(새로고침) 같은 화면이 나온다
- 주문 → 체결 → 취소 뒤: 묶인 현금 = 미체결 매수의 `가격 × 미체결 수량` 합, 계좌 화면의 총 자산 = 현금 + 평가 금액
- 브라우저 콘솔 오류 0건
- `styles.css` 에 hex · rgb 와 토큰 밖 색이 없다. `.kt` 에 주석이 없다
- 라이트 · 다크, 1440px · 1024px · 390px 에서 가로 넘침이 없다
- `DemoListings` 와 `infra/db/stock/V*.sql` 의 시드 종목이 같다
