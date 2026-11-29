#!/usr/bin/env bash
# remote-deploy.sh와 remote-deploy-frontend.sh 공통 시나리오
# shellcheck disable=SC2154
# 호출 전에 SCRIPT(실행할 스크립트), SERVICE(compose 서비스 이름), REPOS(이미지 저장소 배열) 지정

NEW_TAG=$(hex40 a)
PREV_TAG=$(hex40 b)
OLD_TAGS=("$(hex40 1)" "$(hex40 2)" "$(hex40 3)" "$(hex40 4)")

# 배포 폴더와 가짜 명령 상태 준비
deploy_init() {
  stub_init
  DEPLOY_DIR=$TEST_ROOT/deploy
  LOG_DIR=$TEST_ROOT/log
  mkdir -p "$DEPLOY_DIR" "$LOG_DIR"
  : >"$DEPLOY_DIR/.env"
  : >"$DEPLOY_DIR/compose.yaml"
}

# 직전 배포 상태, PREV_TAG가 실행 중이고 이미지가 있음
seed_previous() {
  local repo
  printf 'IMAGE_TAG=%s\n' "$PREV_TAG" >"$DEPLOY_DIR/.env.deploy"
  echo "$PREV_TAG" >"$STATE/running.$SERVICE"
  for repo in "${REPOS[@]}"; do
    seed_image "$repo:$PREV_TAG" 2026-05-01T00:00:00Z
  done
}

seed_image() {
  echo "$1 $2" >>"$STATE/images"
}

# 저장소의 남은 태그 목록, 정렬된 한 줄
image_tags() {
  awk -v p="$1:" 'index($1, p) == 1 { print substr($1, length(p) + 1) }' "$STATE/images" | sort | tr '\n' ' '
}

sorted_tags() {
  printf '%s\n' "$@" | sort | tr '\n' ' '
}

running_tag() {
  cat "$STATE/running.$SERVICE" 2>/dev/null || echo "(중지)"
}

# 표준 입력 3줄, 명령 치환은 끝 줄바꿈을 지우므로 변수에 직접 지정
VALID_INPUT="$NEW_TAG"$'\njipsee-bot\ntest-token\n'

# run_script <표준 입력 본문>, OUT, CODE, LAST(마지막 줄) 설정
# 헬스 체크 대기는 환경 변수 WAIT_TIMEOUT으로 2초로 줄임
run_script() {
  OUT=$(printf '%s' "$1" | env DEPLOY_DIR="$DEPLOY_DIR" LOG_DIR="$LOG_DIR" WAIT_TIMEOUT=2 \
    PATH="$STUBS_DIR:$PATH" bash "$SCRIPT" 2>"$TEST_ROOT/stderr")
  CODE=$?
  LAST=$(printf '%s\n' "$OUT" | tail -n 1)
}

case_success() {
  deploy_init
  seed_previous
  run_script "$VALID_INPUT"
  assert_eq 0 "$CODE" "종료 코드"
  assert_eq "RESULT DEPLOYED" "$LAST" "마지막 줄"
  assert_eq "$NEW_TAG" "$(running_tag)" "실행 중인 태그"
}

case_rolled_back() {
  deploy_init
  seed_previous
  export STUB_UNHEALTHY_TAGS=$NEW_TAG
  run_script "$VALID_INPUT"
  assert_eq 1 "$CODE" "종료 코드"
  assert_eq "RESULT ROLLED_BACK" "$LAST" "마지막 줄"
  assert_eq "$PREV_TAG" "$(running_tag)" "실행 중인 태그"
}

case_rollback_failed() {
  deploy_init
  seed_previous
  export STUB_UNHEALTHY_TAGS="$NEW_TAG $PREV_TAG"
  run_script "$VALID_INPUT"
  assert_eq 1 "$CODE" "종료 코드"
  assert_eq "RESULT ROLLBACK_FAILED" "$LAST" "마지막 줄"
}

# 잘못된 입력 종류: empty, tag, user, token
case_bad_input() {
  local repo input
  case "$1" in
  empty) input="" ;;
  tag) input=$'not-a-tag\njipsee-bot\ntest-token\n' ;;
  user) input="$NEW_TAG"$'\nbad user!\ntest-token\n' ;;
  token) input="$NEW_TAG"$'\njipsee-bot\n\n' ;;
  esac
  deploy_init
  seed_previous
  run_script "$input"
  assert_eq 1 "$CODE" "종료 코드"
  assert_eq "RESULT FAILED" "$LAST" "마지막 줄"
  assert_eq "$PREV_TAG" "$(running_tag)" "실행 중인 태그"
  for repo in "${REPOS[@]}"; do
    assert_eq "$PREV_TAG " "$(image_tags "$repo")" "$repo 남은 이미지"
  done
}

case_first_deploy_failure_stops_service() {
  deploy_init
  export STUB_UNHEALTHY_TAGS=$NEW_TAG
  run_script "$VALID_INPUT"
  assert_eq 1 "$CODE" "종료 코드"
  assert_eq "RESULT FAILED" "$LAST" "마지막 줄"
  assert_eq "(중지)" "$(running_tag)" "실행 중인 태그"
}

# 현재, 직전, 나머지 중 가장 최근 1개, 총 3개만 남고 오래된 이미지는 삭제
case_image_cleanup_keeps_three() {
  local repo
  deploy_init
  seed_previous
  for repo in "${REPOS[@]}"; do
    seed_image "$repo:${OLD_TAGS[0]}" 2026-01-01T00:00:00Z
    seed_image "$repo:${OLD_TAGS[1]}" 2026-02-01T00:00:00Z
    seed_image "$repo:${OLD_TAGS[2]}" 2026-03-01T00:00:00Z
    seed_image "$repo:${OLD_TAGS[3]}" 2026-04-01T00:00:00Z
  done
  run_script "$VALID_INPUT"
  assert_eq "RESULT DEPLOYED" "$LAST" "마지막 줄"
  for repo in "${REPOS[@]}"; do
    assert_eq "$(sorted_tags "$NEW_TAG" "$PREV_TAG" "${OLD_TAGS[3]}")" "$(image_tags "$repo")" "$repo 남은 이미지"
  done
}

# 7일이 지난 deploy-failed 로그만 삭제, 최근 로그와 다른 로그는 유지
case_failed_log_cleanup() {
  deploy_init
  seed_previous
  : >"$LOG_DIR/deploy-failed-1111111.log"
  : >"$LOG_DIR/deploy-failed-2222222.log"
  : >"$LOG_DIR/jipsee.log"
  set_age_days 10 "$LOG_DIR/deploy-failed-1111111.log"
  set_age_days 6 "$LOG_DIR/deploy-failed-2222222.log"
  set_age_days 10 "$LOG_DIR/jipsee.log"
  run_script "$VALID_INPUT"
  assert_eq "RESULT DEPLOYED" "$LAST" "마지막 줄"
  assert_file_missing "$LOG_DIR/deploy-failed-1111111.log" "7일 지난 실패 로그"
  assert_file_exists "$LOG_DIR/deploy-failed-2222222.log" "7일 이내 실패 로그"
  assert_file_exists "$LOG_DIR/jipsee.log" "실패 로그가 아닌 오래된 로그"
}

# 공통 시나리오 실행
run_common_deploy_cases() {
  run_test "배포 성공 시 RESULT DEPLOYED 출력, 종료 코드 0, 새 태그 실행" case_success
  run_test "헬스 체크가 끝내 UP이 아니면 직전 태그로 롤백하고 RESULT ROLLED_BACK 출력, 종료 코드 1" case_rolled_back
  run_test "롤백한 태그도 UP이 아니면 RESULT ROLLBACK_FAILED 출력, 종료 코드 1" case_rollback_failed
  run_test "표준 입력이 비어 있으면 RESULT FAILED 출력, 기존 태그와 이미지 유지" case_bad_input empty
  run_test "이미지 태그가 40자리 16진수가 아니면 RESULT FAILED 출력, 기존 태그와 이미지 유지" case_bad_input tag
  run_test "ghcr 사용자 이름 형식이 틀리면 RESULT FAILED 출력, 기존 태그와 이미지 유지" case_bad_input user
  run_test "토큰이 비어 있으면 RESULT FAILED 출력, 기존 태그와 이미지 유지" case_bad_input token
  run_test "최초 배포가 실패하면 되돌릴 태그가 없어 서비스 중지, RESULT FAILED 출력" case_first_deploy_failure_stops_service
  run_test "배포 성공 후 이미지는 현재, 직전, 가장 최근 나머지 1개로 총 3개만 남김" case_image_cleanup_keeps_three
}
