FROM eclipse-temurin:17-jre-alpine

USER root
ARG JETTY_FOLDER=/app/jetty

RUN addgroup onap && adduser --no-create-home --disabled-password --ingroup onap onap

# wget for fetching jetty, gettext for envsubst
RUN apk update && apk add --no-cache wget gettext

ENV JETTY_HOME=$JETTY_FOLDER-home
ENV JETTY_BASE=$JETTY_FOLDER

RUN mkdir -p "$JETTY_HOME" "$JETTY_BASE" && chown onap:onap "$JETTY_HOME" "$JETTY_BASE"

USER onap
WORKDIR $JETTY_BASE

# The Jetty distribution also includes Java EE 8 modules and Servlet 4 APIs.
RUN wget -q --tries=3 -O "$JETTY_HOME/jetty.tar.gz" \
        https://repo.maven.apache.org/maven2/org/eclipse/jetty/jetty-home/${jetty.version}/jetty-home-${jetty.version}.tar.gz && \
    tar xzf "$JETTY_HOME/jetty.tar.gz" -C "$JETTY_HOME" --strip-components=1 && \
    rm -rf "$JETTY_HOME/jetty.tar.gz" "$JETTY_HOME"/lib/*ee8* "$JETTY_HOME"/lib/jetty-servlet-api-*.jar

# Create required directories
COPY --chown=onap:onap scripts/create_directories.sh $JETTY_FOLDER/
RUN chmod +x $JETTY_FOLDER/create_directories.sh && $JETTY_FOLDER/create_directories.sh

# Set up Jetty modules
COPY --chown=onap:onap files/rewrite-root-to-sdc1.xml $JETTY_BASE/etc/jetty-rewrite-rules.xml
COPY --chown=onap:onap scripts/create_jetty_modules.sh $JETTY_FOLDER/
RUN chmod +x $JETTY_FOLDER/create_jetty_modules.sh && $JETTY_FOLDER/create_jetty_modules.sh

# Copy configuration files
COPY --chown=onap:onap files/webseal.conf.tpl $JETTY_FOLDER/config/sdc-simulator/webseal.conf.tpl
COPY --chown=onap:onap files/log4j2.properties $JETTY_FOLDER/config/sdc-simulator/log4j2.properties
COPY --chown=onap:onap files/http.ini $JETTY_FOLDER/start.d/http.ini
COPY --chown=onap:onap files/https.ini $JETTY_FOLDER/start.d/https.ini
COPY --chown=onap:onap files/ssl.ini $JETTY_FOLDER/start.d/ssl.ini

# Copy keystores
COPY --chown=onap:onap files/org.onap.sdc.trust.jks $JETTY_FOLDER/etc/
COPY --chown=onap:onap files/org.onap.sdc.p12 $JETTY_FOLDER/etc/

ADD --chown=onap:onap WSSimulator*.war $JETTY_FOLDER/webapps/
COPY --chown=onap:onap startup.sh $JETTY_FOLDER/

RUN chmod 770 $JETTY_FOLDER/startup.sh

ENTRYPOINT ["./startup.sh"]
