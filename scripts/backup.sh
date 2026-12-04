#!/usr/bin/env bash
set -euo pipefail

: "${APP_PATH:?}" "${COMPOSE_PROJECT:?}"

TIPO="${1:?Informe o tipo do backup: semanal ou deploy}"
MANTER="${2:?Informe quantos backups desse tipo manter}"
PASTA="$APP_PATH/backups"

case "$TIPO" in
  semanal|deploy) ;;
  *) echo "Tipo de backup inválido: $TIPO" >&2; exit 1 ;;
esac

if ! [[ "$MANTER" =~ ^[1-9][0-9]*$ ]]; then
  echo "Quantidade de backups inválida: $MANTER" >&2
  exit 1
fi

umask 077
mkdir -p "$PASTA"
chmod 700 "$PASTA"

registrar() {
  local linha
  linha="$(date -u '+%Y-%m-%dT%H:%M:%SZ') $TIPO $1"
  echo "$linha" >> "$PASTA/backup.log"
  echo "Backup $TIPO: $1"
}

CONTAINER=$(docker ps -q \
  --filter "label=com.docker.compose.project=$COMPOSE_PROJECT" \
  --filter "label=com.docker.compose.service=postgres")

if [ -z "$CONTAINER" ]; then
  registrar "falhou: container do postgres do projeto $COMPOSE_PROJECT não está rodando"
  exit 1
fi

ARQUIVO="$PASTA/arcana-$TIPO-$(date -u '+%Y-%m-%d-%H%M%S').dump"
PARCIAL="$ARQUIVO.parcial"
trap 'rm -f "$PARCIAL"' EXIT

if ! docker exec "$CONTAINER" sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc' > "$PARCIAL"; then
  registrar "falhou: pg_dump retornou erro"
  exit 1
fi

if ! docker exec -i "$CONTAINER" pg_restore --list < "$PARCIAL" > /dev/null; then
  registrar "falhou: o arquivo gerado não é um backup válido"
  exit 1
fi

mv "$PARCIAL" "$ARQUIVO"
registrar "salvo ${ARQUIVO##*/} ($(du -h "$ARQUIVO" | cut -f1))"

mapfile -t BACKUPS < <(find "$PASTA" -maxdepth 1 -name "arcana-$TIPO-*.dump" -printf '%f\n' | sort -r)
for ANTIGO in "${BACKUPS[@]:$MANTER}"; do
  rm -f -- "$PASTA/$ANTIGO"
  registrar "removido $ANTIGO"
done
