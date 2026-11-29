#!/usr/bin/env bash
# infra/backup/backup.sh 테스트
# backup.sh는 /opt/jipsee로 고정 이동하므로 BASH_ENV로 cd만 테스트 폴더로 돌림
# shellcheck disable=SC1091,SC2034
# shellcheck source=lib.sh
source "$(dirname "${BASH_SOURCE[0]}")/lib.sh"

BUCKET=test-bucket

backup_init() {
  stub_init
  ROOT=$TEST_ROOT/opt
  mkdir -p "$ROOT/backup" "$ROOT/db" "$STATE/s3/$BUCKET/mysql"
  : >"$ROOT/.env"
  : >"$ROOT/db/compose.yaml"
  cat >"$ROOT/backup/backup.env" <<ENV
BACKUP_BUCKET=$BUCKET
S3_ENDPOINT=https://s3.example.invalid
AWS_ACCESS_KEY_ID=test
AWS_SECRET_ACCESS_KEY=test
AWS_DEFAULT_REGION=test
ENV
}

# 버킷에 일자별 백업 N개 생성, 2026-01-01부터 하루씩
seed_backups() {
  local i
  for ((i = 1; i <= $1; i++)); do
    : >"$STATE/s3/$BUCKET/mysql/jipsee-2026010${i}T000000Z.sql.gz"
  done
}

bucket_objects() {
  find "$STATE/s3/$BUCKET/mysql" -type f | sed 's#.*/##' | sort | tr '\n' ' '
}

run_backup() {
  OUT=$(env BASH_ENV="$TESTS_DIR/backup-env.bash" BACKUP_TEST_ROOT="$ROOT" PATH="$STUBS_DIR:$PATH" \
    bash "$INFRA_DIR/backup/backup.sh" 2>&1)
  CODE=$?
}

case_keeps_latest_seven() {
  local i expected=""
  backup_init
  seed_backups 9
  run_backup
  assert_eq 0 "$CODE" "종료 코드"
  # 기존 9개와 새 백업 1개 중 최신 7개만 남음, 새 백업은 가장 최신
  for i in 4 5 6 7 8 9; do
    expected+="jipsee-2026010${i}T000000Z.sql.gz "
  done
  expected+="jipsee-20300101T000000Z.sql.gz "
  assert_eq "$expected" "$(bucket_objects)" "버킷 객체"
}

case_dump_without_completion_fails() {
  backup_init
  seed_backups 9
  local before
  before=$(bucket_objects)
  export STUB_DUMP=truncated
  run_backup
  if [[ "$CODE" -eq 0 ]]; then
    ASSERT_FAILS=$((ASSERT_FAILS + 1))
    echo "종료 코드 0, 비정상 종료 기대"
  fi
  assert_eq "$before" "$(bucket_objects)" "버킷 객체"
}

run_test "백업 후 버킷에 최근 7개만 남기고 오래된 객체 삭제" case_keeps_latest_seven
run_test "덤프에 '-- Dump completed'가 없으면 종료 코드 0이 아니고 업로드와 삭제 없음" case_dump_without_completion_fails

finish_tests
