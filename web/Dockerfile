# Публичная веб-версия лабораторной «Библиотека»: официальный образ GlassFish 8.0.5 (JDK 21)
# + JDBC-драйвер PostgreSQL + WAR. Настройка пула/ресурса и деплой — в custom/init.sh (через asadmin).
FROM ghcr.io/eclipse-ee4j/glassfish:8.0.5

ARG PGJDBC_VERSION=42.7.15
ARG PGJDBC_SHA256=9776fca62dfc84f312d5c1aff9791f6f3cf56d518a8eca4a3a8dca7a95ef8881

USER glassfish
RUN mkdir -p /opt/gfinstall/app \
 && curl -fsSL -o /opt/gfinstall/app/postgresql.jar \
      "https://repo1.maven.org/maven2/org/postgresql/postgresql/${PGJDBC_VERSION}/postgresql-${PGJDBC_VERSION}.jar" \
 && echo "${PGJDBC_SHA256}  /opt/gfinstall/app/postgresql.jar" | sha256sum -c -

COPY --chown=glassfish:glassfish build/library.war /opt/gfinstall/app/library.war
COPY --chown=glassfish:glassfish glassfish/init.sh /opt/gfinstall/custom/init.sh
