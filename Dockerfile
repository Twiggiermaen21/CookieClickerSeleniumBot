FROM maven:3.9-eclipse-temurin-25

# Zależności systemowe potrzebne dla chromedriver pobieranego przez Selenium Managera
RUN apt-get update && apt-get install -y --no-install-recommends \
    ca-certificates \
    curl \
    unzip \
    libglib2.0-0t64 \
    libnss3 \
    libnspr4 \
    libdbus-1-3 \
    libexpat1 \
    libxcb1 \
    libx11-6 \
    libfontconfig1 \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn test-compile -B && mvn test -Dtest=__none__ -Dsurefire.failIfNoSpecifiedTests=false -B

ENTRYPOINT ["mvn", "test", "-B"]
