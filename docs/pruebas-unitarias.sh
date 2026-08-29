#!/usr/bin/env bash
# =====================================================================
# E3 · Pruebas unitarias del backend
#
# Ejecuta la suite JUnit de los cuatro microservicios.
#
# Uso:
#   bash docs/pruebas-unitarias.sh              # todos los microservicios
#   bash docs/pruebas-unitarias.sh ms-reservas  # solo uno
#
# Si hay Maven instalado lo usa directamente; si no, cae en un contenedor
# Maven, de modo que basta con tener Docker (igual que para desplegar).
#
# A diferencia de docs/pruebas-e2e.sh, estas pruebas NO necesitan que el
# entorno este levantado: no tocan la base de datos ni la red.
# =====================================================================
set -u

RAIZ="$(cd "$(dirname "$0")/.." && pwd)"
MODULOS=${*:-"ms-usuarios ms-canchas ms-reservas ms-reportes"}
fallidos=""

if command -v mvn >/dev/null 2>&1; then
  MODO="Maven local ($(mvn -v 2>/dev/null | head -1))"
  ejecutar() { (cd "$RAIZ/backend/$1" && mvn -B test); }
else
  MODO="contenedor Docker (no hay Maven en el PATH)"
  ejecutar() {
    MSYS_NO_PATHCONV=1 docker run --rm \
      -v "$RAIZ/backend:/src" \
      -v canchas-m2:/root/.m2 \
      -w "/src/$1" \
      maven:3.9.9-eclipse-temurin-21 mvn -B test
  }
fi

echo "Ejecutando pruebas unitarias con $MODO"
echo

for modulo in $MODULOS; do
  echo "======================================================"
  echo "  $modulo"
  echo "======================================================"
  # Se descartan los informes anteriores: si una clase de prueba se elimina,
  # su XML quedaria en disco y el detector de fallos leeria datos obsoletos.
  rm -rf "$RAIZ/backend/$modulo/target/surefire-reports"
  if ejecutar "$modulo" 2>&1 | grep -E "Tests run:|BUILD|ERROR.*Test|FAILURE!"; then
    :
  fi
  # grep se traga el codigo de salida de maven, asi que se vuelve a comprobar
  # con la marca que deja surefire en el informe del modulo.
  if grep -rq "failures=\"[1-9]\|errors=\"[1-9]" "$RAIZ/backend/$modulo/target/surefire-reports" 2>/dev/null; then
    fallidos="$fallidos $modulo"
  fi
  echo
done

echo "======================================================"
if [ -n "$fallidos" ]; then
  echo "  HAY PRUEBAS FALLIDAS en:$fallidos"
  echo "======================================================"
  exit 1
fi
echo "  Todas las pruebas unitarias pasaron"
echo "======================================================"
