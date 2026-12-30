# 1) React panosu derlenir
FROM node:22-alpine AS pano
WORKDIR /pano
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# 2) Spring Boot derlenir, pano içine konur
FROM maven:3.9-eclipse-temurin-17 AS derleme
WORKDIR /uygulama
COPY arka-uc/pom.xml ./
COPY arka-uc/src ./src
COPY --from=pano /pano/dist ./src/main/resources/static
RUN mvn -B -q -Dmaven.test.skip=true package

# 3) Yalnızca çalışması için gerekenler kalır
FROM eclipse-temurin:17-jre
WORKDIR /uygulama
COPY --from=derleme /uygulama/target/nobetci.jar .
CMD ["java", "-jar", "nobetci.jar"]
