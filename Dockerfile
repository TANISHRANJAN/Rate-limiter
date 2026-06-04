# ─── Stage 1: Build ──────────────────────────────────────────────

FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /app

# Copy Maven wrapper and pom.xml first

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw

# Download all dependencies (cached layer — speeds up rebuilds)
RUN ./mvnw dependency:resolve -q

# Copy source code and build the JAR
COPY src ./src
RUN ./mvnw clean package -DskipTests -q

# ─── Stage 2: Run ────────────────────────────────────────────────

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Copy only the built JAR from the builder stage
COPY --from=builder /app/target/rate-limiter-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]