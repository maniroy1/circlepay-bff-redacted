# user-bff
Backend for frontend application with user and business application

## Requirements

- Java 17
- Maven 3.9 (or use the included Maven wrapper, `./mvnw`)

## Build and test

```bash
./mvnw clean verify
```

The test suite needs no external services. `UserBffApplicationTests` starts the
application context with an in-memory H2 database and a mock S3 client.

## Run

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

Profiles: `local`, `test`, `prod` (see `src/main/resources/application-*.properties`).
