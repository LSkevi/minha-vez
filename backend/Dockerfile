# Multi-stage build: Maven build, then a slim JRE runtime (ADR-0001, SPEC section 9).
# Build context is the repository root so the parent and engine modules are available.

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

# Cache dependencies: copy poms first, then resolve offline-friendly.
COPY pom.xml ./
COPY engine/pom.xml engine/pom.xml
COPY backend/pom.xml backend/pom.xml
COPY config config
RUN mvn -B -pl engine,backend -am dependency:go-offline

# Copy sources and build the backend (and its engine dependency).
COPY engine/src engine/src
COPY backend/src backend/src
RUN mvn -B -pl backend -am clean package -DskipTests

FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app
RUN useradd --system --uid 10001 appuser
COPY --from=build /workspace/backend/target/backend-*.jar app.jar
USER appuser
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
