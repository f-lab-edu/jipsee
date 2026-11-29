#!/usr/bin/env bash
# 테스트 공통 도구, 각 *.test.sh에서 source
# shellcheck disable=SC2030,SC2031,SC2034
# 테스트마다 하위 셸과 임시 폴더를 새로 생성, 서로 영향 없음

TESTS_DIR=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
INFRA_DIR=$(dirname "$TESTS_DIR")
STUBS_DIR=$TESTS_DIR/stubs

# 가짜 명령이 PATH 앞에 놓이기 전에 진짜 경로 확보
REAL_SLEEP=$(command -v sleep)
REAL_HEAD=$(command -v head)
export REAL_SLEEP REAL_HEAD

PASSED=0
FAILED=0

# run_test <이름> <함수> [인자...]
run_test() {
  local name=$1 out rc
  shift
  out=$(
    ASSERT_FAILS=0
    TEST_ROOT=$(mktemp -d)
    trap 'rm -rf "$TEST_ROOT"' EXIT
    "$@"
    [[ "$ASSERT_FAILS" -eq 0 ]]
  ) 2>&1
  rc=$?
  if [[ "$rc" -eq 0 ]]; then
    PASSED=$((PASSED + 1))
    echo "  ok   - $name"
  else
    FAILED=$((FAILED + 1))
    echo "  FAIL - $name"
    [[ -n "$out" ]] && printf '%s\n' "$out" | sed 's/^/         /'
  fi
}

finish_tests() {
  echo "  통과 $PASSED, 실패 $FAILED"
  [[ "$FAILED" -eq 0 ]]
}

assert_eq() {
  local expected=$1 actual=$2 label=$3
  if [[ "$expected" != "$actual" ]]; then
    ASSERT_FAILS=$((ASSERT_FAILS + 1))
    printf '%s 불일치\n  기대: %s\n  실제: %s\n' "$label" "$expected" "$actual"
  fi
}

assert_file_exists() {
  if [[ ! -e "$1" ]]; then
    ASSERT_FAILS=$((ASSERT_FAILS + 1))
    echo "$2 파일 없음: $1"
  fi
}

assert_file_missing() {
  if [[ -e "$1" ]]; then
    ASSERT_FAILS=$((ASSERT_FAILS + 1))
    echo "$2 파일이 남아 있음: $1"
  fi
}

# 가짜 명령 상태 폴더 초기화, 이미지 목록과 호출 기록과 S3 버킷이 이 아래에 생성
stub_init() {
  STATE=$TEST_ROOT/state
  mkdir -p "$STATE"
  : >"$STATE/images"
  : >"$STATE/calls.log"
  export STUB_STATE=$STATE
  unset STUB_UNHEALTHY_TAGS STUB_PULL_FAIL STUB_DUMP
}

# 40자리 16진수 태그 생성, 인자는 반복할 문자 1개
hex40() {
  printf '%040d' 0 | tr 0 "$1"
}

# N일 전 시각으로 파일 수정 시각 변경, GNU와 BSD date 모두 대응
set_age_days() {
  local days=$1 file=$2 stamp
  stamp=$(date -d "$days days ago" +%Y%m%d%H%M 2>/dev/null || date -v-"${days}"d +%Y%m%d%H%M)
  touch -t "$stamp" "$file"
}
