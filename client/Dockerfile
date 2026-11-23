# trading-console 이미지. client 빌드에서 web 모듈의 배포 번들을 만들고 nginx 가 정적 파일로 내보낸다 (ADR-0008 · ADR-0009).
# 홈서버 Jenkins 의 Docker CLI 에는 buildx 가 없어 classic builder 로 빌드된다. BuildKit 전용 문법을 쓰지 않는다.
# 의존성 내려받기(kotlinNpmInstall)를 소스 복사보다 앞에 두어 소스만 바뀐 빌드에서 그 레이어를 다시 쓴다.
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY gradlew settings.gradle.kts build.gradle.kts gradle.properties ./
COPY gradle ./gradle
COPY kotlin-js-store ./kotlin-js-store
COPY contract/build.gradle.kts ./contract/
COPY core/build.gradle.kts ./core/
COPY demo/build.gradle.kts ./demo/
COPY web/build.gradle.kts ./web/
RUN chmod +x gradlew && ./gradlew kotlinNpmInstall --no-daemon
COPY . .
RUN chmod +x gradlew && ./gradlew :web:jsBrowserDistribution --no-daemon

FROM nginx:stable-alpine AS run
COPY web/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/web/build/dist/js/productionExecutable /usr/share/nginx/html
ARG APP_VERSION=dev
RUN echo "$APP_VERSION" > /usr/share/nginx/html/version.txt
EXPOSE 80
