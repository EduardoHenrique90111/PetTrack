# Imagem para publicar o PetTrack (ex.: Render). Compila com Maven e roda só com o JRE.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package && cp target/faro-*.jar /app/pettrack.jar

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --create-home pettrack && mkdir -p /app/fotos && chown pettrack /app /app/fotos
COPY --from=build /app/pettrack.jar /app/pettrack.jar
USER pettrack
# O plano grátis do Render tem 512 MB de memória.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -Xss512k -XX:TieredStopAtLevel=1 -Djava.awt.headless=true"
EXPOSE 8080
CMD ["java", "-jar", "/app/pettrack.jar"]
