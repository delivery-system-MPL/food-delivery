# syntax=docker/dockerfile:1
# Copyright 2026 The food-delivery Authors
# SPDX-License-Identifier: Apache-2.0

FROM bellsoft/liberica-openjdk-alpine:25-cds AS compiler
WORKDIR /build

COPY gradlew .
RUN chmod +x gradlew
COPY gradle ./gradle
COPY build.gradle.kts settings.gradle.kts ./

COPY src ./src
RUN --mount=type=cache,target=/root/.gradle ./gradlew bootJar --no-daemon -x test

FROM bellsoft/liberica-openjre-alpine:25-cds AS extractor
WORKDIR /extraction

COPY --from=compiler /build/build/libs/*.jar application.jar

RUN java -Djarmode=tools -jar application.jar extract --layers --launcher --destination extracted

FROM bellsoft/liberica-openjre-alpine:25-cds
WORKDIR /application

COPY --from=extractor /extraction/extracted/dependencies/ ./
COPY --from=extractor /extraction/extracted/spring-boot-loader/ ./
COPY --from=extractor /extraction/extracted/application/ ./

RUN java -XX:AOTCacheOutput=app.aot \
    -Dspring.flyway.enabled=false \
    -Dspring.jpa.hibernate.ddl-auto=none \
    -Dspring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect \
    -Dspring.datasource.url=jdbc:postgresql://localhost:5432/aot-training \
    -Dspring.datasource.username=aot \
    -Dspring.datasource.password=aot \
    -Dspring.context.exit=onRefresh \
    org.springframework.boot.loader.launch.JarLauncher

ENTRYPOINT ["java", "-XX:AOTCache=app.aot", "org.springframework.boot.loader.launch.JarLauncher", "--spring.profiles.active=prod"]
