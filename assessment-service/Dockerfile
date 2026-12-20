# Étape 1 : compiler l'application avec Maven
FROM maven:3.10-eclipse-temurin-21-alpine AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
# Compile et crée le .jar, sans lancer les tests : je les lance avant, sur mon PC (IntelliJ ou ./mvnw test).
# Même commande que les autres services, pour garder des Dockerfiles identiques
# -DskipTests : -D donne un réglage à Maven, skipTests = sauter les tests
RUN mvn package -DskipTests

# Étape 2 : on repart d'une petite image neuve, c'est elle qui sera livrée
# jre : juste de quoi lancer Java, sans compilateur. alpine : un Linux très léger
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
# Sans ces deux lignes, l'application tournerait en administrateur (root)
# On crée un utilisateur normal, app, sans mot de passe (-D), puis on l'utilise
RUN adduser -D app
USER app
# Prend le .jar créé à l'étape 1 (build) et le renomme app.jar
COPY --from=build /app/target/*.jar app.jar
# Simple information : l'application écoute sur le port 8083
EXPOSE 8083
# Commande lancée au démarrage du conteneur
ENTRYPOINT ["java", "-jar", "app.jar"]
