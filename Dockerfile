# Build: mvn senza MariaDB4j (DB esterno). Contesto = root del repo (serve ./frontend)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml ./
COPY backend ./backend
COPY frontend ./frontend
RUN mvn -q -B -DskipTests '-P!embedded-db' package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /src/backend/target/slaeditor.war app.war
ENV PORT=8080 BIND_ADDRESS=0.0.0.0
EXPOSE 8080
ENTRYPOINT ["java","-Xms32m","-Xmx128m","-XX:+UseSerialGC","-XX:TieredStopAtLevel=1","-jar","app.war"]
