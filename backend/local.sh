#!/usr/bin/env bash
# 로컬 실행: ./backend/local.sh api | ./backend/local.sh batch <Job 이름>
set -euo pipefail
cd "$(dirname "$0")/.."
app=${1:-}
if [[ $app != api && ! ($app == batch && -n ${2:-}) ]]; then
  echo "사용법: $0 api | $0 batch <Job 이름>" >&2
  exit 1
fi
services=(mysql)
[[ $app == api ]] && services+=(redis)
docker compose -f backend/compose.yaml up -d --wait "${services[@]}"
docker compose -f backend/compose.yaml -f backend/compose.schema.yaml run --rm flyway
conf=backend/core/src/main/resources/jipsee-core-local.yml
[[ -f "$conf" ]] || cp "$conf.example" "$conf"
cd backend
if [[ "$app" = batch ]]; then
  # DATA_GO_KR_KEY가 환경 변수에 없으면 ~/.config/jipsee/env에서 읽음
  if [[ -z "${DATA_GO_KR_KEY:-}" || -z "${LAW_OC:-}" ]] && [[ -f ~/.config/jipsee/env ]]; then
    given_data_go_kr_key=${DATA_GO_KR_KEY:-}
    given_law_oc=${LAW_OC:-}
    # shellcheck source=/dev/null
    set -a && . ~/.config/jipsee/env && set +a
    [[ -z "$given_data_go_kr_key" ]] || export DATA_GO_KR_KEY=$given_data_go_kr_key
    [[ -z "$given_law_oc" ]] || export LAW_OC=$given_law_oc
  fi
  JIPSEE_BATCH_RUN_JOB=$2 ./gradlew :batch:bootRun
else
  # ~/.config/jipsee/env에서 구글 값을 읽음
  if [[ -f ~/.config/jipsee/env ]]; then
    # shellcheck source=/dev/null
    set -a && . ~/.config/jipsee/env && set +a
  fi
  ./gradlew :api:bootRun
fi
