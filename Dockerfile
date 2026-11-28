# trading-server 백엔드 공용 런타임 이미지. 모듈마다 Dockerfile 을 두지 않고 compose 에서 APP 을 넘긴다.
#   APP: bootJar 이름 = 모듈 이름 (예: account-service → deploy/jars/account-service.jar, trading.spring-service)
# jar 는 이미지 안에서 빌드하지 않는다. deploy/deploy.sh 가 Gradle 한 번으로 deploy/jars/ 에 만들어 둔다 (ADR-0013).
# 홈서버 Jenkins 의 Docker CLI 에는 buildx 가 없어 classic builder 로 빌드된다. BuildKit 전용 문법(RUN --mount 등)을 쓰지 않는다.
FROM eclipse-temurin:25-jre
ARG APP
WORKDIR /app
COPY deploy/jars/${APP}.jar app.jar
USER 65534:65534
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60", "-XX:+UseSerialGC", "-jar", "/app/app.jar"]
