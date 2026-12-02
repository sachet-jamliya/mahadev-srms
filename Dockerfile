# syntax=docker/dockerfile:1
#
# Builds the whole app (React screens + Spring Boot backend) into one small image.
# Nothing needs to be installed on the machine except Docker. See docs/docker.md.

# Stages 1 and 2 always run on the builder's own chip ($BUILDPLATFORM): their output (web files and a .jar) works on
# any chip, so building for Intel PCs on an Apple Mac stays fast. Only stage 3 is made per chip.

# ---- 1. Build the React screens ----
FROM --platform=$BUILDPLATFORM node:26-slim AS frontend
WORKDIR /build/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY frontend/ ./
RUN npm run build

# ---- 2. Build the backend, with the screens inside it ----
FROM --platform=$BUILDPLATFORM eclipse-temurin:25-jdk AS backend
WORKDIR /build
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
# Download Maven and all libraries first, so code changes don't re-download them.
RUN --mount=type=cache,target=/root/.m2 ./mvnw -q -B dependency:go-offline
COPY src/ src/
COPY --from=frontend /build/frontend/dist/ src/main/resources/static/
RUN --mount=type=cache,target=/root/.m2 ./mvnw -q -B -DskipTests package \
    && cp target/srms-0.0.1-SNAPSHOT.jar /build/app.jar

# ---- 3. Run it on a Java runtime only ----
FROM eclipse-temurin:25-jre
RUN groupadd --system srms \
    && useradd --system --gid srms --home-dir /app srms \
    && mkdir -p /app /data/documents \
    && chown -R srms:srms /app /data
WORKDIR /app
COPY --from=backend /build/app.jar app.jar
USER srms
ENV SRMS_DOCUMENTS_DIR=/data/documents \
    TZ=Asia/Kolkata \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
VOLUME ["/data/documents"]
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
