# ---- Etapa 1: COMPILAR (con Maven y Java 17) ----
FROM maven:3.9-eclipse-temurin-17 AS construccion
WORKDIR /app

# Copiamos primero el pom.xml y luego el código fuente
COPY pom.xml .
COPY src ./src

# Los mismos comandos que ejecutas tú en tu terminal
RUN mvn -q compile dependency:copy-dependencies -DincludeScope=runtime

# ---- Etapa 2: EJECUTAR (imagen pequeña, solo con Java) ----
FROM eclipse-temurin:17-jre
WORKDIR /app

# Nos llevamos solo lo compilado y las librerías, no Maven ni el código
COPY --from=construccion /app/target/classes ./classes
COPY --from=construccion /app/target/dependency ./dependency

# En Linux el separador del classpath es ":" (en Windows era ";")
CMD ["java", "-cp", "classes:dependency/*", "es.udit.chat.ServidorWebSocket"]