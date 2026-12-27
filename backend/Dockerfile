
# ==========================================
# Stage 1: Build Spring Boot application
# ==========================================
FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /app

# Copy Maven configuration first for dependency caching
COPY pom.xml .

RUN mvn -B -ntp dependency:go-offline

# Copy application source
COPY src ./src

# Build executable Spring Boot JAR
RUN mvn -B -ntp clean package -DskipTests


# ==========================================
# Stage 2: Production runtime
# ==========================================
FROM eclipse-temurin:17-jre

WORKDIR /app

# Create non-root application user
RUN groupadd --system spring && \
    useradd --system --gid spring --home-dir /app spring

# Copy executable JAR from build stage
COPY --from=build /app/target/*.jar app.jar

# Set application ownership
RUN chown spring:spring /app/app.jar

USER spring

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
