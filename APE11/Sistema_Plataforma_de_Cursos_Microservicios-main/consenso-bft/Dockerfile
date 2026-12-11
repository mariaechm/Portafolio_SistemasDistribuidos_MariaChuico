FROM eclipse-temurin:21-jdk

# Fuentes para que JFreeChart pueda dibujar las graficas en modo headless
RUN apt-get update \
 && apt-get install -y --no-install-recommends fontconfig fonts-dejavu-core \
 && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY lib/ lib/
COPY src/ src/
RUN javac -encoding UTF-8 -cp "lib/*" -d bin src/*.java

ENV RESULTADOS=/app/resultados
CMD ["java", "-cp", "bin:lib/*", "NodoBFT"]
