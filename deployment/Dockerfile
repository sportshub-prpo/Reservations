FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /build

COPY pom.xml .
COPY reservation-api/pom.xml reservation-api/
COPY reservation-services/pom.xml reservation-services/
COPY reservation-persistence/pom.xml reservation-persistence/

COPY reservation-api/src reservation-api/src
COPY reservation-services/src reservation-services/src
COPY reservation-persistence/src reservation-persistence/src

RUN mvn -B package -DskipTests

FROM eclipse-temurin:25-jre
WORKDIR /app

COPY --from=build /build/reservation-api/target/quarkus-app/lib/ lib/
COPY --from=build /build/reservation-api/target/quarkus-app/*.jar ./
COPY --from=build /build/reservation-api/target/quarkus-app/app/ app/
COPY --from=build /build/reservation-api/target/quarkus-app/quarkus/ quarkus/

USER 1000

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "quarkus-run.jar"]