#!/usr/bin/env bash

set -o errexit
set -o errtrace
set -o nounset
set -o pipefail

pkill -9 -f spring-petclinic || echo "Failed to kill any apps"

docker compose kill || echo "No docker containers are running"

echo "Running infra"
docker compose up -d grafana-server prometheus-server tracing-server

find_jar() {
    local jar
    for jar in "$1"/target/*.jar; do
        [ -e "$jar" ] || continue
        case "$jar" in
            *-stubs.jar) continue ;;
            *) echo "$jar"; return 0 ;;
        esac
    done
    echo "No executable JAR found in $1/target" >&2
    return 1
}

echo "Running apps"
mkdir -p target
nohup java -jar "$(find_jar spring-petclinic-config-server)" --server.port=8888 --spring.profiles.active=chaos-monkey > target/config-server.log 2>&1 &
echo "Waiting for config server to start"
sleep 20
nohup java -jar "$(find_jar spring-petclinic-discovery-server)" --server.port=8761 --spring.profiles.active=chaos-monkey > target/discovery-server.log 2>&1 &
echo "Waiting for discovery server to start"
sleep 20
nohup java -jar "$(find_jar spring-petclinic-customers-service)" --server.port=8081 --spring.profiles.active=chaos-monkey > target/customers-service.log 2>&1 &
nohup java -jar "$(find_jar spring-petclinic-visits-service)" --server.port=8082 --spring.profiles.active=chaos-monkey > target/visits-service.log 2>&1 &
nohup java -jar "$(find_jar spring-petclinic-vets-service)" --server.port=8083 --spring.profiles.active=chaos-monkey > target/vets-service.log 2>&1 &
nohup java -jar "$(find_jar spring-petclinic-genai-service)" --server.port=8084 --spring.profiles.active=chaos-monkey > target/genai-service.log 2>&1 &
nohup java -jar "$(find_jar spring-petclinic-api-gateway)" --server.port=8080 --spring.profiles.active=chaos-monkey > target/gateway-service.log 2>&1 &
nohup java -jar "$(find_jar spring-petclinic-admin-server)" --server.port=9090 --spring.profiles.active=chaos-monkey > target/admin-server.log 2>&1 &
echo "Waiting for apps to start"
sleep 60
