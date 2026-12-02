FROM 172.31.2.100:5000/java_tzdata_dejavu:openjdk-8-jre-alpine

# replace source
#RUN sh -c "sed -i 's/dl-cdn.alpinelinux.org/mirrors.aliyun.com/g' /etc/apk/repositories"

# set timezone
#RUN sh -c 'apk add -U tzdata'
#RUN sh -c 'cp /usr/share/zoneinfo/Asia/Shanghai /etc/localtime'


ADD *.jar  app.jar
VOLUME /tmp
VOLUME /target
RUN sh -c 'touch /app.jar'

ENTRYPOINT ["java","-Djava.security.egd=file:/dev/./urandom","-Xms128m","-Xmx1024m","-jar","/app.jar"]
