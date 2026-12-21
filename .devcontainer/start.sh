#!/usr/bin/env bash
# Runs every time the codespace starts: MySQL, webapp deploy, Tomcat.
set -uo pipefail

REPO_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TOMCAT_HOME="/opt/tomcat"

echo "==> Starting MySQL"
sudo service mysql start

echo "==> Loading .env into Tomcat"
if [ -f "$REPO_DIR/.env" ]; then
  printf 'set -a\n. "%s/.env"\nset +a\n' "$REPO_DIR" > "$TOMCAT_HOME/bin/setenv.sh"
else
  echo "WARNING: $REPO_DIR/.env not found; the app will use default settings"
fi

WAR=""
for candidate in "$REPO_DIR/Velora.war" "$REPO_DIR/dist/Velora.war"; do
  if [ -f "$candidate" ]; then WAR="$candidate"; break; fi
done
if [ -n "$WAR" ]; then
  echo "==> Deploying $(basename "$WAR") as ROOT"
  rm -rf "$TOMCAT_HOME/webapps/ROOT" "$TOMCAT_HOME/webapps/ROOT.war"
  cp "$WAR" "$TOMCAT_HOME/webapps/ROOT.war"
else
  echo "WARNING: Velora.war not found in the repo root or dist/; nothing deployed"
fi

echo "==> Restarting Tomcat"
"$TOMCAT_HOME/bin/shutdown.sh" 2>/dev/null || true
sleep 2
"$TOMCAT_HOME/bin/startup.sh"
