#!/usr/bin/env bash
set -euo pipefail

CONTAINER_NAME="${MYSQL_CONTAINER:-minimart-mysql}"

docker exec "$CONTAINER_NAME" mysql -uroot -proot -e "
DROP DATABASE IF EXISTS minimart;
CREATE DATABASE minimart CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
GRANT ALL PRIVILEGES ON minimart.* TO 'minimart'@'%';
FLUSH PRIVILEGES;
"

echo "Database 'minimart' has been reset. Start backend with profile 'dev' to re-run Flyway V1 & V2."
