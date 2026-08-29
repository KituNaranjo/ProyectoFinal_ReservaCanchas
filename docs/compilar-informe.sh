#!/usr/bin/env bash
# Compila docs/Informe-General.tex a docs/pdf/Informe-General.pdf.
#
# Son dos pasadas obligatorias: la primera escribe el indice y la segunda lo
# lee. Los archivos auxiliares se borran solo al final; borrarlos entre
# pasadas deja el PDF con la tabla de contenido vacia.
set -eu

RAIZ="$(cd "$(dirname "$0")/.." && pwd)"
IMAGEN="pandoc-canchas:latest"
FUENTES="C:/Windows/Fonts"

if ! docker image inspect "$IMAGEN" >/dev/null 2>&1; then
  echo "Falta la imagen $IMAGEN. Crearla asi:"
  echo "  docker pull pandoc/latex:latest"
  echo "  docker run --name tex --entrypoint sh pandoc/latex:latest -c \\"
  echo "    'tlmgr update --self && tlmgr install titlesec enumitem newunicodechar fvextra needspace'"
  echo "  docker commit tex $IMAGEN && docker rm tex"
  exit 1
fi

for pasada in 1 2; do
  echo "Pasada $pasada de 2"
  MSYS_NO_PATHCONV=1 docker run --rm \
    -v "$FUENTES:/fonts:ro" \
    -v "$RAIZ/docs:/data" -w /data \
    --entrypoint xelatex "$IMAGEN" \
    -interaction=nonstopmode -output-directory=/data/pdf \
    Informe-General.tex 2>&1 | grep -E "^!|Output written" || true
done

if grep -q "undefined" "$RAIZ/docs/pdf/Informe-General.log" 2>/dev/null; then
  echo "AVISO: quedan referencias sin resolver"
fi

entradas=$(grep -c "{section}" "$RAIZ/docs/pdf/Informe-General.toc" 2>/dev/null || echo 0)
echo "Secciones en el indice: $entradas"
[ "$entradas" -gt 0 ] || { echo "ERROR: el indice quedo vacio"; exit 1; }

rm -f "$RAIZ/docs/pdf/Informe-General".{aux,log,out,toc}
echo "Listo: docs/pdf/Informe-General.pdf"
