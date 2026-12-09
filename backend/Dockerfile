# 后端镜像：Maven 构建 + JRE 运行（非 root）
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:17-jre
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd -r pathloom \
    && useradd -r -g pathloom pathloom
WORKDIR /app
COPY --from=build /app/target/pathloom-backend-1.0.0.jar app.jar
RUN chown -R pathloom:pathloom /app
ENV TZ=Asia/Shanghai
USER pathloom
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
