FROM eclipse-temurin:17-jre-alpine


USER root
ARG JETTY_FOLDER=/app/jetty

# Install necessary packages and dependencies
RUN set -ex && \
    apk update && \
    apk upgrade --no-cache && \
    apk add --no-cache --virtual .build-deps \
        build-base libffi-dev libxml2-dev libressl-dev wget

ENV JETTY_BASE=$JETTY_FOLDER

RUN mkdir -p $JETTY_FOLDER/config/onboarding-be $JETTY_FOLDER/etc $JETTY_FOLDER/logs $JETTY_FOLDER/otel \
    $JETTY_FOLDER/resources $JETTY_FOLDER/temp $JETTY_FOLDER/webapps

# Download OpenTelemetry Java Agent
RUN wget -q https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/download/v${opentelemetry-javaagent.version}/opentelemetry-javaagent.jar \
    --tries=3 -O $JETTY_FOLDER/otel/opentelemetry-javaagent.jar

COPY lib/ $JETTY_FOLDER/lib/
COPY onboarding-be-*.jar $JETTY_FOLDER/onboarding-be.jar
COPY api-docs.war $JETTY_FOLDER/webapps/
COPY startup.sh $JETTY_FOLDER/

RUN chmod 755 $JETTY_FOLDER/startup.sh

#Copy configuration files
COPY files/logback.xml $JETTY_FOLDER/config/onboarding-be/
COPY files/org.onap.sdc.p12 $JETTY_FOLDER/etc/
COPY files/org.onap.sdc.trust.jks $JETTY_FOLDER/etc/
COPY files/base_template.yaml $JETTY_BASE/resources/
COPY files/base_template.env $JETTY_BASE/resources/

RUN apk del .build-deps && chmod -R a+rX $JETTY_FOLDER && chmod 1777 $JETTY_FOLDER/logs

USER 65534
WORKDIR $JETTY_FOLDER
ENTRYPOINT ["sh", "-c", "exec \"${JETTY_BASE}/startup.sh\""]
