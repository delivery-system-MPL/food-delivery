/*
 * Copyright 2026 The food-delivery Authors
 * SPDX-License-Identifier: Apache-2.0
 */

import org.gradle.process.CommandLineArgumentProvider

plugins {
    java
    id("org.springframework.boot") version "4.2.0"
    id("io.spring.dependency-management") version "1.1.7"
    id("io.freefair.lombok") version "9.8.3"
}

group = "ru.fooddelivery"
version = "0.0.1-SNAPSHOT"
description = "FoodDeliverySystem"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

configurations {
    create("mockitoAgent")
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")

    implementation("org.mapstruct:mapstruct:1.6.3")
    annotationProcessor("org.mapstruct:mapstruct-processor:1.6.3")
    annotationProcessor("org.projectlombok:lombok-mapstruct-binding:0.2.0")

    testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
    testImplementation("org.springframework.boot:spring-boot-starter-flyway-test")
    testImplementation("org.springframework.boot:spring-boot-starter-security-test")
    testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    add("mockitoAgent", "org.mockito:mockito-core") { isTransitive = false }
}

tasks.named("jar") {
    enabled = false
}

tasks.named<JavaCompile>("compileJava") {
    options.compilerArgs.add("-Amapstruct.defaultComponentModel=spring")
}

tasks.named<Test>("test") {
    useJUnitPlatform()
    include("**/*Test.class", "**/*IT.class")
    jvmArgumentProviders.add(CommandLineArgumentProvider {
        listOf("-javaagent:${configurations["mockitoAgent"].asPath}")
    })
}
