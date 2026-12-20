#!/usr/bin/env bash
# infra/nginx/update-cloudflare-ips.sh 테스트
# shellcheck disable=SC1091,SC2034
# shellcheck source=lib.sh
source "$(dirname "${BASH_SOURCE[0]}")/lib.sh"

OLD_RANGE="192.0.2.0/24"

cf_init() {
  stub_init
  SNIPPET=$TEST_ROOT/snippets/jipsee-cloudflare-realip.conf
  mkdir -p "$(dirname "$SNIPPET")"
  printf 'set_real_ip_from %s;\nreal_ip_header CF-Connecting-IP;\n' "$OLD_RANGE" >"$SNIPPET"
  OLD_CONTENT=$(cat "$SNIPPET")
  printf '173.245.48.0/20\n103.21.244.0/22\n' >"$STATE/v4"
  printf '2400:cb00::/32\n2606:4700::/32' >"$STATE/v6"
  export STUB_CF_V4=$STATE/v4 STUB_CF_V6=$STATE/v6
}

run_update() {
  OUT=$(env SNIPPET="$SNIPPET" PATH="$STUBS_DIR:$PATH" bash "$INFRA_DIR/nginx/update-cloudflare-ips.sh" 2>&1)
  CODE=$?
}

assert_failed_and_kept() {
  if [[ "$CODE" -eq 0 ]]; then
    ASSERT_FAILS=$((ASSERT_FAILS + 1))
    echo "종료 코드 0, 비정상 종료 기대"
  fi
  assert_eq "$OLD_CONTENT" "$(cat "$SNIPPET")" "스니펫 내용"
  if grep -q 'nginx -s reload' "$STATE/calls.log"; then
    ASSERT_FAILS=$((ASSERT_FAILS + 1))
    echo "실패했는데 nginx 설정을 다시 읽음"
  fi
}

case_replaces_snippet() {
  cf_init
  run_update
  assert_eq 0 "$CODE" "종료 코드"
  assert_eq "set_real_ip_from 173.245.48.0/20;
set_real_ip_from 103.21.244.0/22;
set_real_ip_from 2400:cb00::/32;
set_real_ip_from 2606:4700::/32;
real_ip_header CF-Connecting-IP;
real_ip_recursive off;" "$(grep -v '^#' "$SNIPPET" | grep -v '^$')" "스니펫 내용"
  assert_eq "nginx -t
nginx -s reload" "$(grep '^nginx' "$STATE/calls.log")" "nginx 호출 순서"
}

case_malformed_line_keeps_snippet() {
  cf_init
  printf '173.245.48.0/20\n999.1.1.1/20\n' >"$STATE/v4"
  run_update
  assert_failed_and_kept
}

case_malformed_ipv6_keeps_snippet() {
  cf_init
  printf '2400:cb00::/32\nnot-a-range\n' >"$STATE/v6"
  run_update
  assert_failed_and_kept
}

case_empty_list_keeps_snippet() {
  cf_init
  : >"$STATE/v6"
  run_update
  assert_failed_and_kept
}

case_nginx_test_failure_restores_snippet() {
  cf_init
  export STUB_NGINX_TEST_FAIL=1
  run_update
  assert_failed_and_kept
}

case_download_failure_keeps_snippet() {
  cf_init
  export STUB_CF_FAIL=1
  run_update
  assert_failed_and_kept
}

run_test "정상 응답이면 스니펫을 새 대역으로 교체하고 nginx -t 뒤에 설정을 다시 읽음" case_replaces_snippet
run_test "IPv4 목록에 형식이 맞지 않는 줄이 있으면 기존 스니펫을 유지하고 종료 코드가 0이 아님" case_malformed_line_keeps_snippet
run_test "IPv6 목록에 형식이 맞지 않는 줄이 있으면 기존 스니펫을 유지하고 종료 코드가 0이 아님" case_malformed_ipv6_keeps_snippet
run_test "목록이 비어 있으면 기존 스니펫을 유지하고 종료 코드가 0이 아님" case_empty_list_keeps_snippet
run_test "nginx -t가 실패하면 기존 스니펫으로 되돌리고 설정을 다시 읽지 않으며 종료 코드가 0이 아님" case_nginx_test_failure_restores_snippet
run_test "다운로드가 실패하면 기존 스니펫을 유지하고 종료 코드가 0이 아님" case_download_failure_keeps_snippet

finish_tests
