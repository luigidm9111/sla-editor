#!/usr/bin/env bash
# BOZZA - NON eseguita. Passi da root (ssh -i ~/.ssh/hermes_cloud_admin root@127.0.0.1). Controlla df -h / (>=3G) prima.
# Vedi ~/.hermes/workspace/portfolio-ai/slaeditor-env.md per motivazioni e stime RAM.
set -euo pipefail
APPDIR=/home/hermes/.hermes/workspace/projects/slaeditor
ENVF=/home/hermes/.hermes/ws-secrets/slaeditor.env
[ "$(id -u)" = 0 ] || { echo "serve root"; exit 1; }
[ "$(df --output=avail -BG / | tail -1 | tr -dc 0-9)" -ge 3 ] || { echo "disco < 3G"; exit 1; }

# 1) pacchetti
nice -n 10 ionice -c3 apt-get install -y --no-install-recommends maven mariadb-server

# 2) MariaDB low-mem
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

# 3) DB, utente, env file (password generata, mai stampata)
PW=$(openssl rand -base64 18 | tr -d '/+=')
mariadb -e "CREATE DATABASE IF NOT EXISTS slaeditor CHARACTER SET utf8mb4; CREATE USER IF NOT EXISTS 'slaeditor'@'127.0.0.1' IDENTIFIED BY '$PW'; GRANT ALL ON slaeditor.* TO 'slaeditor'@'127.0.0.1';"
install -d -o hermes -g hermes "$(dirname "$ENVF")" "$APPDIR"
printf 'DB_URL=jdbc:mysql://127.0.0.1:3306/slaeditor?useUnicode=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true\nDB_USER=slaeditor\nDB_PASSWORD=%s\n' "$PW" >"$ENVF"
chown hermes:hermes "$ENVF"; chmod 600 "$ENVF"

# 4) build come utente hermes (repo gia' clonato in $SRC) e copia WAR
SRC=${SRC:-/home/hermes/.hermes/workspace/portfolio-ai/sla-editor}
sudo -u hermes env MAVEN_OPTS=-Xmx256m nice -n 10 mvn -q -f "$SRC/pom.xml" -DskipTests '-P!embedded-db' package
install -o hermes -g hermes "$SRC/backend/target/slaeditor.war" "$APPDIR/slaeditor.war"

# 5) systemd
install -m 644 "$SRC/deploy/slaeditor.service" /etc/systemd/system/slaeditor.service
systemctl daemon-reload && systemctl enable --now slaeditor

# 6) Caddy (come utente hermes): backup, aggiungere deploy/Caddyfile.snippet, validate, restart
echo "Manuale: cp ~/caddy/Caddyfile ~/caddy/Caddyfile.bak-slaeditor-\$(date +%Y%m%d%H%M); cat $SRC/deploy/Caddyfile.snippet >> ~/caddy/Caddyfile; ~/.local/bin/caddy validate --config ~/caddy/Caddyfile; systemctl --user restart hermes-caddy"
echo "Verifica: curl -s 127.0.0.1:9190/SLAEDITOR/rest/health ; ps -o rss,args -C java"
