plugins {
    `java-library`
    `java-test-fixtures`
}

dependencies {
    compileOnly("io.swagger.core.v3:swagger-annotations-jakarta:2.2.38")
    api("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("io.github.openfeign.querydsl:querydsl-jpa:7.8")
    annotationProcessor("io.github.openfeign.querydsl:querydsl-apt:7.8:jpa")
    runtimeOnly("com.mysql:mysql-connector-j")

    testFixturesApi("org.springframework.boot:spring-boot-starter-test")
    testFixturesApi("org.springframework.boot:spring-boot-testcontainers")
    testFixturesApi("org.testcontainers:testcontainers-junit-jupiter")
    testFixturesApi("org.testcontainers:testcontainers-mysql")
    testFixturesApi("org.springframework.boot:spring-boot-starter-flyway")
    testFixturesRuntimeOnly("org.flywaydb:flyway-mysql")
}
