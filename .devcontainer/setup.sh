#!/usr/bin/env bash
# One-time setup for the Velora codespace: MySQL, database import, Tomcat 9.
set -euo pipefail

REPO_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TOMCAT_VERSION="9.0.125"
TOMCAT_HOME="/opt/tomcat"

echo "==> Installing MySQL server, unzip, wget"
sudo apt-get update
sudo DEBIAN_FRONTEND=noninteractive apt-get install -y mysql-server unzip wget

echo "==> Starting MySQL"
sudo service mysql start

echo "==> Creating the velora database user"
sudo mysql -e "CREATE USER IF NOT EXISTS 'velora'@'localhost' IDENTIFIED BY 'velora'; GRANT ALL PRIVILEGES ON *.* TO 'velora'@'localhost' WITH GRANT OPTION; FLUSH PRIVILEGES;"

echo "==> Importing velora.sql"
sudo mysql < "$REPO_DIR/velora.sql"

echo "==> Installing Tomcat $TOMCAT_VERSION"
if [ ! -d "$TOMCAT_HOME" ]; then
  wget -q "https://dlcdn.apache.org/tomcat/tomcat-9/v${TOMCAT_VERSION}/bin/apache-tomcat-${TOMCAT_VERSION}.zip" -O /tmp/tomcat.zip
  sudo mkdir -p "$TOMCAT_HOME"
  sudo unzip -q /tmp/tomcat.zip -d /tmp/tomcat-extract
  sudo cp -r "/tmp/tomcat-extract/apache-tomcat-${TOMCAT_VERSION}/." "$TOMCAT_HOME/"
  sudo chown -R "$USER" "$TOMCAT_HOME"
fi

echo "==> Setup complete"
