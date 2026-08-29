#!/usr/bin/env bash
# =====================================================================
# E3 · Pruebas funcionales de extremo a extremo
#
# Ejercita las ocho reglas de negocio (RN-01 a RN-08) y la matriz de
# permisos del alcance funcional, atravesando el API Gateway igual que
# lo hace el frontend.
#
# Uso:
#   bash docs/pruebas-e2e.sh                     # contra http://localhost:8080
#   API=http://localhost:8090 bash docs/pruebas-e2e.sh
#
# Requiere: curl y python3 (o python) en el PATH, y el entorno levantado
# con `docker compose up -d`.
#
# El script es idempotente: puede ejecutarse varias veces seguidas sobre
# la misma base sin dejar datos que hagan fallar la siguiente corrida.
# =====================================================================
set -u

API="${API:-http://localhost:8080}"
# Detecta un Python realmente funcional. En Windows, "python3" suele
# resolver al acceso directo de Microsoft Store, que no ejecuta nada: por eso
# no basta con command -v, hay que probarlo.
PY=""
for candidato in python python3 py; do
  if command -v "$candidato" >/dev/null 2>&1 && "$candidato" -c "print(1)" >/dev/null 2>&1; then
    PY="$candidato"; break
  fi
done
if [ -z "$PY" ]; then
  echo "ERROR: no se encontro un interprete de Python funcional (se probo python, python3 y py)." >&2
  exit 2
fi
RESP="$(dirname "$0")/.respuesta.json"
ok=0; fallo=0

trap 'rm -f "$RESP"' EXIT

# ------------------------------------------------------------- utilidades

login() {
  curl -s -X POST "$API/api/auth/login" -H "Content-Type: application/json" \
    -d "{\"email\":\"$1\",\"password\":\"$2\"}" \
    | "$PY" -c "import sys,json;print(json.load(sys.stdin).get('token',''))" 2>/dev/null
}

# cod METODO RUTA TOKEN [CUERPO] -> imprime el codigo HTTP y deja el cuerpo en $RESP
cod() {
  local m=$1 u=$2 t=$3 b=${4:-}
  if [ -n "$b" ]; then
    curl -s -o "$RESP" -w "%{http_code}" -X "$m" "$API$u" \
      -H "Authorization: Bearer $t" -H "Content-Type: application/json" -d "$b"
  else
    curl -s -o "$RESP" -w "%{http_code}" -X "$m" "$API$u" -H "Authorization: Bearer $t"
  fi
}

# verificar DESCRIPCION ESPERADO OBTENIDO
verificar() {
  if [ "$2" = "$3" ]; then
    echo "  OK    $1  ($3)"; ok=$((ok+1))
  else
    echo "  FALLO $1  esperado=$2 obtenido=$3"
    head -c 300 "$RESP" 2>/dev/null; echo
    fallo=$((fallo+1))
  fi
}

json() { "$PY" -c "import json,sys;d=json.load(open('$RESP'));print($1)" 2>/dev/null; }

fecha() { "$PY" -c "import datetime;print(datetime.date.today()+datetime.timedelta(days=$1))"; }

echo "Ejecutando pruebas contra $API"
echo

# ====================================================== 1. Autenticacion
echo "== Autenticacion y control de acceso =="
ADMIN=$(login admin@canchas.com 'Admin123!')
CARLOS=$(login carlos@mail.com 'User123!')
MARIA=$(login maria@mail.com 'User123!')

[ -n "$ADMIN" ]  && verificar "login del administrador" "si" "si" || verificar "login del administrador" "si" "no"
[ -n "$CARLOS" ] && verificar "login del usuario final" "si" "si" || verificar "login del usuario final" "si" "no"

c=$(curl -s -o "$RESP" -w "%{http_code}" -X POST "$API/api/auth/login" \
    -H "Content-Type: application/json" -d '{"email":"ana@mail.com","password":"User123!"}')
verificar "un usuario inactivo no puede entrar" "401" "$c"

c=$(curl -s -o "$RESP" -w "%{http_code}" -X POST "$API/api/auth/login" \
    -H "Content-Type: application/json" -d '{"email":"carlos@mail.com","password":"incorrecta"}')
verificar "contrasena incorrecta" "401" "$c"

c=$(curl -s -o "$RESP" -w "%{http_code}" "$API/api/canchas")
verificar "sin token la API se rechaza" "401" "$c"

# ================================================ 2. Catalogo — RN-07
echo
echo "== Catalogo de canchas (RN-07) =="
SUFIJO=$(date +%s)
NOMBRE="Prueba automatizada $SUFIJO"

c=$(cod GET "/api/canchas?activa=true" "$CARLOS")
verificar "el usuario final consulta el catalogo" "200" "$c"

c=$(cod POST "/api/canchas" "$CARLOS" \
  "{\"nombre\":\"$NOMBRE\",\"deporteCodigo\":\"PADEL\",\"horaApertura\":\"07:00\",\"horaCierre\":\"22:00\",\"duracionBloqueMinutos\":60}")
verificar "RN-07 el usuario final NO puede crear canchas" "403" "$c"

c=$(cod POST "/api/canchas" "$ADMIN" \
  "{\"nombre\":\"$NOMBRE\",\"deporteCodigo\":\"TENIS\",\"horaApertura\":\"08:00\",\"horaCierre\":\"20:00\",\"duracionBloqueMinutos\":60,\"ubicacion\":\"Bloque de pruebas\"}")
verificar "RN-07 el administrador crea una cancha" "201" "$c"
CANCHA_NUEVA=$(json "d['id']")

c=$(cod POST "/api/canchas" "$ADMIN" \
  "{\"nombre\":\"$NOMBRE\",\"deporteCodigo\":\"TENIS\",\"horaApertura\":\"08:00\",\"horaCierre\":\"20:00\",\"duracionBloqueMinutos\":60}")
verificar "no se admite un nombre de cancha duplicado" "409" "$c"

c=$(cod POST "/api/canchas" "$ADMIN" \
  "{\"nombre\":\"Horario imposible $SUFIJO\",\"deporteCodigo\":\"TENIS\",\"horaApertura\":\"22:00\",\"horaCierre\":\"08:00\",\"duracionBloqueMinutos\":60}")
verificar "el cierre no puede ser anterior a la apertura" "409" "$c"

# ============================================ 3. Disponibilidad — RN-01
echo
echo "== Consulta de disponibilidad (RN-01) =="
MANANA=$(fecha 1)
PASADO=$(fecha -3)

c=$(cod GET "/api/disponibilidad?canchaId=$CANCHA_NUEVA&fecha=$MANANA" "$CARLOS")
verificar "grilla de disponibilidad de la cancha nueva" "200" "$c"
BLOQUES=$(json "len(d['bloques'])")
verificar "RN-01 grilla de 08:00 a 20:00 en bloques de 60 min = 12 bloques" "12" "$BLOQUES"

# ================================= 4. Creacion de reservas — RN-01/02/06
echo
echo "== Creacion de reservas (RN-01, RN-02, RN-06) =="
c=$(cod POST "/api/reservas" "$CARLOS" \
  "{\"canchaId\":$CANCHA_NUEVA,\"fecha\":\"$MANANA\",\"horaInicio\":\"09:00\"}")
verificar "reserva valida sobre un bloque libre" "201" "$c"
RESERVA=$(json "d['id']")

c=$(cod POST "/api/reservas" "$MARIA" \
  "{\"canchaId\":$CANCHA_NUEVA,\"fecha\":\"$MANANA\",\"horaInicio\":\"09:00\"}")
verificar "RN-02 el bloque ya ocupado se rechaza" "409" "$c"

c=$(cod POST "/api/reservas" "$CARLOS" \
  "{\"canchaId\":$CANCHA_NUEVA,\"fecha\":\"$MANANA\",\"horaInicio\":\"09:30\"}")
verificar "RN-01 hora desalineada con la grilla (09:30)" "409" "$c"

c=$(cod POST "/api/reservas" "$CARLOS" \
  "{\"canchaId\":$CANCHA_NUEVA,\"fecha\":\"$MANANA\",\"horaInicio\":\"23:00\"}")
verificar "RN-01 hora fuera del horario de atencion" "409" "$c"

c=$(cod POST "/api/reservas" "$CARLOS" \
  "{\"canchaId\":$CANCHA_NUEVA,\"fecha\":\"$PASADO\",\"horaInicio\":\"09:00\"}")
verificar "no se reserva en una fecha pasada" "409" "$c"

c=$(cod POST "/api/reservas" "$CARLOS" "{\"canchaId\":3,\"fecha\":\"$MANANA\",\"horaInicio\":\"15:00\"}")
verificar "no se reserva un bloque en mantenimiento" "409" "$c"

c=$(cod POST "/api/reservas" "$ADMIN" \
  "{\"canchaId\":$CANCHA_NUEVA,\"fecha\":\"$MANANA\",\"horaInicio\":\"10:00\"}")
verificar "el administrador NO crea reservas" "403" "$c"

echo "  -- RN-06: el seed deja 2 reservas activas por usuario, el tope es 3 --"
c=$(cod POST "/api/reservas" "$CARLOS" \
  "{\"canchaId\":$CANCHA_NUEVA,\"fecha\":\"$MANANA\",\"horaInicio\":\"11:00\"}")
verificar "RN-06 la cuarta reserva activa se rechaza" "409" "$c"

# ============================= 5. Cancelacion — RN-03, RN-04, RN-05
echo
echo "== Cancelacion (RN-03, RN-04, RN-05) =="
c=$(cod POST "/api/reservas/$RESERVA/cancelar" "$MARIA" '{}')
verificar "RN-03 otro usuario NO puede cancelar" "403" "$c"

cod GET "/api/reservas/mias" "$CARLOS" >/dev/null
PASADA=$(json "[r['id'] for r in d if r['estado']=='FINALIZADA'][0]")
c=$(cod POST "/api/reservas/$PASADA/cancelar" "$CARLOS" '{}')
verificar "RN-04 no se cancela una reserva ya transcurrida" "409" "$c"

c=$(cod POST "/api/reservas/$RESERVA/cancelar" "$CARLOS" '{"motivo":"Prueba automatizada"}')
verificar "RN-03 el dueno cancela su propia reserva" "200" "$c"

cod GET "/api/disponibilidad?canchaId=$CANCHA_NUEVA&fecha=$MANANA" "$CARLOS" >/dev/null
LIBRE=$(json "[b for b in d['bloques'] if b['horaInicio']=='09:00'][0]['estado']")
verificar "RN-05 el bloque cancelado vuelve a estar libre" "DISPONIBLE" "$LIBRE"

c=$(cod POST "/api/reservas/$RESERVA/cancelar" "$CARLOS" '{}')
verificar "una reserva cancelada no se cancela dos veces" "409" "$c"

echo "  -- RN-03: el administrador puede cancelar cualquier reserva --"
c=$(cod POST "/api/reservas" "$MARIA" \
  "{\"canchaId\":$CANCHA_NUEVA,\"fecha\":\"$MANANA\",\"horaInicio\":\"12:00\"}")
verificar "maria crea una reserva" "201" "$c"
DE_MARIA=$(json "d['id']")

c=$(cod POST "/api/reservas/$DE_MARIA/cancelar" "$ADMIN" '{"motivo":"Mantenimiento imprevisto"}')
verificar "RN-03 el administrador cancela una reserva ajena" "200" "$c"

# ============================================================ 6. RN-08
echo
echo "== Estados de la reserva (RN-08) =="
cod GET "/api/reservas/mias" "$CARLOS" >/dev/null
ESTADOS=$(json "sorted({r['estado'] for r in d})")
echo "        estados presentes en el historial: $ESTADOS"
TIENE=$(json "'si' if any(r['estado']=='FINALIZADA' for r in d) else 'no'")
verificar "RN-08 el planificador marca como FINALIZADA lo ya transcurrido" "si" "$TIENE"

# =============================================== 7. Matriz de permisos
echo
echo "== Matriz de permisos =="
c=$(cod GET "/api/reservas" "$CARLOS");  verificar "el usuario final NO ve el listado global" "403" "$c"
c=$(cod GET "/api/reservas" "$ADMIN");   verificar "el administrador ve el listado global" "200" "$c"
c=$(cod GET "/api/usuarios" "$ADMIN");   verificar "el administrador lista usuarios" "200" "$c"
c=$(cod GET "/api/usuarios" "$CARLOS");  verificar "el usuario final NO lista usuarios" "403" "$c"
c=$(cod PATCH "/api/usuarios/1/estado" "$ADMIN" '{"activo":false}')
verificar "un administrador no puede inactivarse a si mismo" "409" "$c"

# ========================================================= 8. Reportes
echo
echo "== Reportes (solo ADMINISTRADOR) =="
D1=$(fecha -30); D2=$(fecha 0)

c=$(cod GET "/api/reportes/tablero?desde=$D1&hasta=$D2" "$CARLOS")
verificar "el usuario final NO accede a los reportes" "403" "$c"

c=$(cod GET "/api/reportes/tablero?desde=$D1&hasta=$D2" "$ADMIN")
verificar "el administrador obtiene el tablero completo" "200" "$c"
echo "        ocupacion global: $(json "str(d['ocupacion']['porcentajeOcupacionGlobal'])+'%'")" \
     "($(json "d['ocupacion']['horasReservadasTotales']")h de $(json "d['ocupacion']['horasDisponiblesTotales']")h)"
echo "        reservas: $(json "d['reservasPorPeriodo']['totalReservas']")" \
     "· cancelaciones: $(json "d['cancelaciones']['totalCancelaciones']")" \
     "· tasa: $(json "str(d['cancelaciones']['tasaCancelacion'])+'%'")"
echo "        por deporte: $(json "[(x['etiqueta'],x['reservas']) for x in d['reservasPorPeriodo']['porDeporte']]")"

COHERENTE=$(json "'si' if 0 <= d['ocupacion']['porcentajeOcupacionGlobal'] <= 100 and d['ocupacion']['horasDisponiblesTotales'] > 0 else 'no'")
verificar "los indicadores son coherentes" "si" "$COHERENTE"

SIN_SOLAPE=$(json "'si' if not ({x['canchaId'] for x in d['demanda']['mayorDemanda']} & {x['canchaId'] for x in d['demanda']['menorDemanda']}) else 'no'")
verificar "mayor y menor demanda no se solapan" "si" "$SIN_SOLAPE"

c=$(cod GET "/api/reportes/ocupacion" "$ADMIN");            verificar "reporte de ocupacion" "200" "$c"
c=$(cod GET "/api/reportes/reservas-por-periodo" "$ADMIN"); verificar "reporte de reservas por periodo" "200" "$c"
c=$(cod GET "/api/reportes/cancelaciones" "$ADMIN");        verificar "reporte de cancelaciones" "200" "$c"
c=$(cod GET "/api/reportes/demanda" "$ADMIN");              verificar "reporte de demanda" "200" "$c"

c=$(cod GET "/api/reportes/ocupacion?desde=$D2&hasta=$D1" "$ADMIN")
verificar "un rango de fechas invertido se rechaza" "400" "$c"

# ========================================================== 9. Limpieza
echo
echo "== Limpieza =="
cod PATCH "/api/canchas/$CANCHA_NUEVA/estado" "$ADMIN" '{"activa":false}' >/dev/null
echo "  la cancha de prueba quedo inactivada (no se elimina: preserva el historico)"

echo
echo "======================================================"
printf "  Pruebas correctas: %s     fallidas: %s\n" "$ok" "$fallo"
echo "======================================================"
[ "$fallo" -eq 0 ]
