# Étape 1 : Construction avec Maven
FROM maven:3.9.6-eclipse-temurin-21 AS builder
WORKDIR /app
# On copie d'abord le pom.xml pour télécharger les dépendances (mise en cache Docker)
COPY pom.xml .
RUN mvn dependency:go-offline -B
# On copie ensuite le code source et on build
COPY src ./src
RUN mvn clean package -Dmaven.test.skip=true

# Étape 2 : Exécution avec JRE allégé
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=builder /app/target/*.jar app.jar
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.jar"]
