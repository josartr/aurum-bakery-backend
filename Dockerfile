# ==============================================================================
# Multi-stage Dockerfile para microservicios Java 21 + Gradle (Kotlin DSL)
# Uso: docker build --build-arg SERVICE_NAME=user-auth-service -t tienda/user-auth-service .
# ==============================================================================

FROM gradle:8.13-jdk21-alpine AS builder
WORKDIR /workspace

ARG SERVICE_NAME
RUN test -n "$SERVICE_NAME" || (echo "ERROR: SERVICE_NAME build-arg is required" && exit 1)

# Copiar configuración raíz de Gradle para cachear dependencias
COPY settings.gradle.kts build.gradle.kts ./
COPY api-gateway/build.gradle.kts ./api-gateway/build.gradle.kts
COPY bff-service/build.gradle.kts ./bff-service/build.gradle.kts
COPY user-auth-service/build.gradle.kts ./user-auth-service/build.gradle.kts
COPY catalog-service/build.gradle.kts ./catalog-service/build.gradle.kts
COPY contact-service/build.gradle.kts ./contact-service/build.gradle.kts

# Copiar código fuente de todos los módulos y compilar el servicio objetivo
COPY . .
RUN gradle :${SERVICE_NAME}:bootJar --no-daemon -x test

# ==============================================================================
# Imagen final ligera con JRE 21 Alpine
# ==============================================================================
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

ARG SERVICE_NAME

RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

COPY --from=builder /workspace/${SERVICE_NAME}/build/libs/*.jar app.jar

EXPOSE 8080 8081 8082 8083 8084

ENTRYPOINT ["java", "-XX:+UseZGC", "-XX:+ZGenerational", "-Djava.security.egd=file:/dev/urandom", "-jar", "/app/app.jar"]
