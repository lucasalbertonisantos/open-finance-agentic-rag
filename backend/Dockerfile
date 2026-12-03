FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN sed -i 's/\r$//' mvnw && sh mvnw -q -B dependency:go-offline
COPY src src
RUN sh mvnw -q -B package -DskipTests

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
# The user has no home folder, so the embedding model is cached in /models, usually a volume
RUN useradd --system app && mkdir /models && chown app /models
ENV OPENFINANCE_EMBEDDING_CACHEDIRECTORY=/models
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
