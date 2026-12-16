#!/bin/sh

# Set up Jetty modules for sdc-simulator
cd "$JETTY_BASE" || exit 1
exec java -jar "$JETTY_HOME/start.jar" --add-modules=ee10-deploy,http,https,rewrite
