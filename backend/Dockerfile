FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY backend/pom.xml backend/
COPY backend/src backend/src
COPY frontend frontend
COPY database database
RUN mvn -B -f backend/pom.xml package -DskipTests
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
RUN useradd --system --uid 10001 shop && mkdir uploads && chown shop uploads
COPY --from=build /src/backend/target/shopsphere-1.0.0.jar shop.jar
USER shop
EXPOSE 8080
ENV SERVER_ADDRESS=0.0.0.0
ENTRYPOINT ["java","-jar","shop.jar"]
