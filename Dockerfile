# 基础镜像
FROM eclipse-temurin:21-jdk

# author
MAINTAINER wangdiankun

# 设置时区为上海
RUN /bin/cp /usr/share/zoneinfo/Asia/Shanghai /etc/localtime && \
    echo "Asia/Shanghai" > /etc/timezone

# 安装字体与python运行时
RUN apt-get update && \
    apt-get install -y --no-install-recommends fontconfig fonts-dejavu-core python3 tzdata && \
    fc-cache -f && \
    rm -rf /var/lib/apt/lists/*

# 创建目录
RUN mkdir -p /opt/lumkon/app/lumkon.server.com

# 指定路径
WORKDIR /opt/lumkon/app/lumkon.server.com

# 暴露端口
EXPOSE 8000

# 设置 JVM 参数
ENV JAVA_OPTS="\
    -server \
    -Duser.timezone=GMT+08 \
    -Xms2048m \
    -Xmx2048m \
    -XX:MaxMetaspaceSize=512m \
    -XX:+UseZGC \
    -Djava.awt.headless=true \
    -Dsun.net.client.defaultConnectTimeout=60000 \
    -Dsun.net.client.defaultReadTimeout=60000 \
    -Djmagick.systemclassloader=no \
    -Dnetworkaddress.cache.ttl=300 \
    -Dsun.net.inetaddr.ttl=300 \
    -XX:+HeapDumpOnOutOfMemoryError \
    -XX:HeapDumpPath=/opt/lumkon/logs \
    -XX:ErrorFile=/opt/lumkon/logs/hs_err_pid%p.log"

# 启动服务
ENTRYPOINT java ${JAVA_OPTS} \
    -Dspring.config.location=file:./application-prod.yml \
    -Dlogging.config=file:./logback.xml \
    -Dloader.path=./lib \
    -jar ./lumkon-2.0.0-SNAPSHOT.jar