FROM node:24-bookworm-slim AS web
WORKDIR /app
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ .
ARG VITE_DEMO_LOGIN=false
RUN npm run build && npm prune --omit=dev

FROM maven:3.9-eclipse-temurin-21 AS api
WORKDIR /app
COPY backend/pom.xml .
COPY backend/src src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
COPY --from=web /usr/local/bin/node /usr/local/bin/node
RUN node --version
COPY --from=web /app/dist dist
COPY --from=web /app/node_modules node_modules
COPY --from=api /app/target/*.jar app.jar
COPY frontend/server.mjs scripts/start-cloud.sh ./
USER 10001:10001
ENV SPRING_PROFILES_ACTIVE=cloud HOST=0.0.0.0 API_TARGET=http://127.0.0.1:18081
CMD ["bash", "start-cloud.sh"]
