FROM node:22-bookworm-slim AS frontend
WORKDIR /build/frontend
ENV SCARF_ANALYTICS=false
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
COPY architecture/openapi.yaml /build/architecture/openapi.yaml
RUN npm run build

FROM maven:3.9.11-eclipse-temurin-25 AS backend
WORKDIR /build
COPY backend/pom.xml backend/pom.xml
RUN mvn -B -ntp -f backend/pom.xml dependency:go-offline
COPY backend/src/ backend/src/
COPY --from=frontend /build/frontend/dist/ frontend/dist/
RUN mvn -B -ntp -f backend/pom.xml -DskipTests package

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN mkdir /app/data && chown -R 10001:10001 /app
COPY --from=backend --chown=10001:10001 /build/backend/target/workharbor-hr.jar app.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-Xmx256m", "-jar", "/app/app.jar"]
