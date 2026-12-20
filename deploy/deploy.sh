#!/usr/bin/env bash
# Generic deployment example (Debian/Ubuntu + MariaDB + systemd + Caddy).
# Review paths, user and domain in deploy/Caddyfile.snippet before running as root.
set -euo pipefail

APPUSER=${APPUSER:-slaeditor}
APPDIR=${APPDIR:-/opt/slaeditor}
ENVF=${ENVF:-/etc/slaeditor/slaeditor.env}
SRC=${SRC:-/opt/src/sla-editor}

[ "$(id -u)" = 0 ] || { echo "Run as root"; exit 1; }
[ "$(df --output=avail -BG / | tail -1 | tr -dc 0-9)" -ge 3 ] || { echo "Need >= 3G free disk"; exit 1; }

apt-get install -y --no-install-recommends maven mariadb-server
id -u "$APPUSER" >/dev/null 2>&1 || useradd --system --home-dir "$APPDIR" --shell /usr/sbin/nologin "$APPUSER"

cat >/etc/mysql/mariadb.conf.d/99-slaeditor-lowmem.cnf <<'CNF'
[mysqld]
bind-address = 127.0.0.1
skip-name-resolve
skip-log-bin
performance_schema = OFF
innodb_buffer_pool_size = 24M
innodb_log_file_size = 16M
max_connections = 15
character-set-server = utf8mb4
CNF
mkdir -p /etc/systemd/system/mariadb.service.d
printf '[Service]\nMemoryMax=160M\nNice=5\n' >/etc/systemd/system/mariadb.service.d/lowmem.conf
systemctl daemon-reload && systemctl restart mariadb

PW=$(openssl rand -base64 18 | tr -d '/+=')
mariadb -e "CREATE DATABASE IF NOT EXISTS slaeditor CHARACTER SET utf8mb4; CREATE USER IF NOT EXISTS 'slaeditor'@'127.0.0.1' IDENTIFIED BY '$PW'; GRANT ALL ON slaeditor.* TO 'slaeditor'@'127.0.0.1';"
install -d -o "$APPUSER" -g "$APPUSER" "$(dirname "$ENVF")" "$APPDIR"
printf 'DB_URL=jdbc:mysql://127.0.0.1:3306/slaeditor?useUnicode=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true\nDB_USER=slaeditor\nDB_PASSWORD=%s\n' "$PW" >"$ENVF"
chown "$APPUSER:$APPUSER" "$ENVF" && chmod 600 "$ENVF"

MAVEN_OPTS=-Xmx256m mvn -q -f "$SRC/pom.xml" -DskipTests '-P!embedded-db' package
install -o "$APPUSER" -g "$APPUSER" "$SRC/backend/target/slaeditor.war" "$APPDIR/slaeditor.war"
install -m 644 "$SRC/deploy/slaeditor.service" /etc/systemd/system/slaeditor.service
systemctl daemon-reload && systemctl enable --now slaeditor

echo "Add deploy/Caddyfile.snippet (adapted to your domain) to /etc/caddy/Caddyfile, then:"
echo "  caddy validate --config /etc/caddy/Caddyfile && systemctl reload caddy"
echo "Health check: curl -s http://127.0.0.1:9190/SLAEDITOR/rest/health"
