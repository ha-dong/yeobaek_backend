# 1단계: Java 17(JDK)로 jar 파일을 만든다
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app

# 라이브러리 목록이 그대로면 내려받은 것을 다시 쓰도록 빌드 설정부터 복사
COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
RUN chmod +x gradlew && ./gradlew dependencies --configuration runtimeClasspath --no-daemon -q > /dev/null

COPY src ./src
RUN ./gradlew bootJar --no-daemon

# 2단계: 실행에 필요한 것(JRE + jar)만 담는다
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/build/libs/*.jar app.jar

# application.yaml · application-oauth.yml 은 이미지에 넣지 않는다
#   → Render 의 Secret Files(/etc/secrets/) + SPRING_CONFIG_ADDITIONAL_LOCATION 으로 읽음
EXPOSE 10000
ENTRYPOINT ["java", "-jar", "app.jar"]
