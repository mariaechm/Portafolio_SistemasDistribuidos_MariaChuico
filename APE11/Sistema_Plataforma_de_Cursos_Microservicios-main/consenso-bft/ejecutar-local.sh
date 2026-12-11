#!/usr/bin/env bash
# Levanta los nodos de consenso en este equipo, sin Docker (cada nodo es un proceso Java).
#
#   ./ejecutar-local.sh 4          -> P1, P2, P3 y P7 (los 4 microservicios)
#   ./ejecutar-local.sh 7          -> P1 ... P7
#   ./ejecutar-local.sh agregar    -> agrega P4, P5 y P6 a los 4 que ya estan corriendo (N pasa de 4 a 7)
#   ./ejecutar-local.sh detener    -> detiene todos los nodos
#
# Por defecto valida en modo "simulada". Para usar las APIs reales del LMS (levantado con
# docker compose en este mismo equipo) ejecute:
#   VALIDACION=api TRANSACCIONES="<idEstudiante>|<idCurso>;<idEstudiante>|<idCurso2>" ./ejecutar-local.sh 4
set -e
cd "$(dirname "$0")"
mkdir -p logs resultados

if [ "$1" = "detener" ]; then
  if [ -f logs/pids ]; then kill $(cat logs/pids) 2>/dev/null || true; rm -f logs/pids; fi
  echo "Nodos detenidos."
  exit 0
fi

N="${1:-4}"
[ "$N" = "agregar" ] || javac -encoding UTF-8 -cp "lib/*" -d bin src/*.java

nombre() {
  case "$1" in
    1) echo "ms-usuarios" ;;       2) echo "ms-evaluaciones" ;;   3) echo "ms-certificados" ;;
    4) echo "api-gateway" ;;       5) echo "ms-usuarios-r2" ;;    6) echo "ms-certificados-r2" ;;
    7) echo "ms-cursos" ;;
  esac
}
health() {
  case "$1" in
    1|5) echo "http://localhost:3004/api/v1/health" ;;  2) echo "http://localhost:8083/actuator/health" ;;
    3|6) echo "http://localhost:8004/health" ;;         4) echo "http://localhost:4000/health" ;;
    7) echo "http://localhost:8081/actuator/health" ;;
  esac
}

PEERS="1=http://localhost:9101,2=http://localhost:9102,3=http://localhost:9103,4=http://localhost:9104,5=http://localhost:9105,6=http://localhost:9106,7=http://localhost:9107"
if [ "$N" = "7" ]; then IDS="1 2 3 4 5 6 7"; elif [ "$N" = "agregar" ]; then IDS="4 5 6"; else IDS="1 2 3 7"; fi

for i in $IDS; do
  NODO_ID=$i SERVICIO=$(nombre $i) PUERTO=$((9100 + i)) PEERS="$PEERS" \
  SERVICIO_HEALTH_URL=$(health $i) VALIDACION="${VALIDACION:-simulada}" \
  USUARIOS_URL="${USUARIOS_URL:-http://localhost:3004}" CURSOS_URL="${CURSOS_URL:-http://localhost:8081}" \
  TRANSACCIONES="${TRANSACCIONES:-}" RESULTADOS=resultados \
    nohup java -cp "bin:lib/*" NodoBFT > "logs/nodo$i.log" 2>&1 &
  echo $! >> logs/pids
  echo "P$i $(nombre $i) -> http://localhost:$((9100 + i))  (log: logs/nodo$i.log)"
done
echo
echo "Espere unos segundos a que termine la eleccion Bully y abra el panel: http://localhost:9107/panel"
