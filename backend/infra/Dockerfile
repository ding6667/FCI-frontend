# 三个业务服务（fci-gateway / fci-auth / fci-employee）共用的运行镜像。
# 构建上下文为项目根 fci-backend/，JAR_FILE 为相对项目根的产物路径，
# 由 compose 以 build.args 传入（见 docker-compose.yml）。
FROM eclipse-temurin:17-jre

ARG JAR_FILE=fci-employee/target/fci-employee.jar

WORKDIR /app

# 健康检查依赖 curl；tzdata 保证容器内时区与 JVM 一致。
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl tzdata \
 && rm -rf /var/lib/apt/lists/*

ENV TZ=Asia/Shanghai \
    JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"

COPY ${JAR_FILE} /app/app.jar

EXPOSE 9000 9100 9999

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]