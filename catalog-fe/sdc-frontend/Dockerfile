FROM eclipse-temurin:11-jre-alpine

USER root
ARG JETTY_FOLDER=/app/jetty

# Install dependencies and create the application folder
RUN apk upgrade --no-cache && \
    apk add --no-cache curl jq && \
    mkdir -p $JETTY_FOLDER/etc $JETTY_FOLDER/logs $JETTY_FOLDER/otel && chmod 1777 $JETTY_FOLDER/logs

ENV JETTY_BASE=$JETTY_FOLDER

# Download the OpenTelemetry Java Agent. The self-signed keystore serves the HTTPS connector unless a deployment
# configures its own; the passwords are the defaults FeServer uses, as Jetty's distribution did.
RUN wget -q https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/download/v${opentelemetry-javaagent.version}/opentelemetry-javaagent.jar \
    -O $JETTY_FOLDER/otel/opentelemetry-javaagent.jar && \
    keytool -genkeypair -alias jetty -keyalg RSA -keysize 2048 -validity 3650 -dname "CN=sdc-fe" \
    -storetype JKS -keystore $JETTY_FOLDER/etc/keystore -storepass storepwd -keypass keypwd

# Add the application jar, its libraries and the static files of the two UIs
COPY lib/ $JETTY_FOLDER/lib/
COPY webapp/ $JETTY_FOLDER/webapp/
COPY catalog-fe-*.jar $JETTY_FOLDER/catalog-fe.jar

# Add scripts and configuration files
COPY startup.sh $JETTY_FOLDER/
COPY artifacts/scripts/setup-keystore-truststore.sh $JETTY_FOLDER/
COPY artifacts/scripts/ready-probe.sh $JETTY_FOLDER/
COPY artifacts/files/catalog-fe/* $JETTY_FOLDER/config/catalog-fe/
COPY artifacts/files/logging /tmp/logback.xml
COPY artifacts/files/onboardingfe/* $JETTY_FOLDER/config/onboarding-fe/
COPY artifacts/scripts/env_variables.sh $JETTY_FOLDER/

# Add keystore and truststore files
COPY artifacts/files/org.onap.sdc.p12 $JETTY_FOLDER/etc/
COPY artifacts/files/org.onap.sdc.trust.jks $JETTY_FOLDER/etc/

# Set permissions
RUN chmod 755 $JETTY_FOLDER/startup.sh $JETTY_FOLDER/setup-keystore-truststore.sh $JETTY_FOLDER/ready-probe.sh && \
    chmod 755 $JETTY_FOLDER/config/catalog-fe/* $JETTY_FOLDER/config/onboarding-fe/* && \
    chmod 644 $JETTY_FOLDER/etc/* && chmod -R a+rX $JETTY_FOLDER

USER 65534
WORKDIR $JETTY_FOLDER

ENTRYPOINT [ "sh", "-c", "${JETTY_BASE}/startup.sh" ]
