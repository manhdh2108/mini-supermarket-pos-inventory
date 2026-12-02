#!/usr/bin/env bash
set -euo pipefail

CONTAINER_NAME="${MYSQL_CONTAINER:-mini-supermarket-mysql}"
ROOT_PASSWORD="${MYSQL_ROOT_PASSWORD:-root}"

docker exec "$CONTAINER_NAME" mysql -uroot -p"$ROOT_PASSWORD" -e "
DROP DATABASE IF EXISTS mini_supermarket;
CREATE DATABASE mini_supermarket CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
GRANT ALL PRIVILEGES ON mini_supermarket.* TO 'supermarket'@'%';
FLUSH PRIVILEGES;
"

echo "Database 'mini_supermarket' has been reset. Start backend with profile 'dev' to re-run Flyway V1 & V2."
