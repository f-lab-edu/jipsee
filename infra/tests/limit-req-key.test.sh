#!/usr/bin/env bash
# shellcheck disable=SC1091,SC2016,SC2034
# shellcheck source=lib.sh
source "$(dirname "${BASH_SOURCE[0]}")/lib.sh"

NGINX_IMAGE=nginx:1.24-alpine

if ! command -v docker >/dev/null 2>&1 || ! docker info >/dev/null 2>&1; then
  echo "  docker를 쓸 수 없어 건너뜀"
  exit 0
fi

extract_key_block() {
  awk '/^map[[:space:]]+[$]binary_remote_addr[[:space:]]/ { on = 1 } on { print } on && /^}/ { exit }' \
    "$INFRA_DIR/nginx/jipsee-web.conf"
}

start_nginx() {
  NAME=jipsee-limit-key-test-$$
  CONF=$TEST_ROOT/nginx.conf
  {
    echo 'events {}'
    echo 'http {'
    extract_key_block
    echo '  limit_req_zone $jipsee_limit_key zone=probe:1m rate=1r/m;'
    echo '  server {'
    echo '    listen 8080;'
    echo '    set_real_ip_from 0.0.0.0/0;'
    echo '    set_real_ip_from ::/0;'
    echo '    real_ip_header X-Forwarded-For;'
    echo '    limit_req_status 429;'
    echo '    location / {'
    echo '      limit_req zone=probe;'
    echo '      root /usr/share/nginx/html;'
    echo '    }'
    echo '  }'
    echo '}'
  } >"$CONF"
  docker run -d --rm --name "$NAME" -v "$CONF:/etc/nginx/nginx.conf:ro" "$NGINX_IMAGE" >/dev/null
  local tries=0
  until docker exec "$NAME" wget -q -O /dev/null --header 'X-Forwarded-For: 192.0.2.250' http://127.0.0.1:8080/ 2>/dev/null; do
    tries=$((tries + 1))
    if [[ "$tries" -ge 50 ]]; then
      echo "nginx 컨테이너가 응답하지 않음"
      docker logs "$NAME" 2>&1 | tail -5
      stop_nginx
      return 1
    fi
    sleep 0.2
  done
}

stop_nginx() {
  docker rm -f "$NAME" >/dev/null 2>&1
}

probe() {
  if docker exec "$NAME" wget -q -O /dev/null --header "X-Forwarded-For: $1" http://127.0.0.1:8080/ 2>/dev/null; then
    echo 200
  else
    echo 429
  fi
}

case_key() {
  local label=$1 first=$2 second=$3 expected=$4
  start_nginx || {
    ASSERT_FAILS=$((ASSERT_FAILS + 1))
    return
  }
  assert_eq 200 "$(probe "$first")" "$label 첫 요청"
  assert_eq "$expected" "$(probe "$second")" "$label 두 번째 요청"
  stop_nginx
}

case_config_valid() {
  start_nginx || {
    ASSERT_FAILS=$((ASSERT_FAILS + 1))
    return
  }
  assert_eq 0 "$(docker exec "$NAME" nginx -t >/dev/null 2>&1 && echo 0 || echo 1)" "nginx -t"
  stop_nginx
}

run_test "키 블록과 시험용 설정이 nginx -t를 통과함" case_config_valid
run_test "동일한 /64의 IPv6 주소는 한 키를 공유해 두 번째 요청이 429임" case_key "동일한 /64" 2001:db8:1:2::1 2001:db8:1:2:ffff:ffff:ffff:ffff 429
run_test "다른 /64의 IPv6 주소는 키가 달라 두 번째 요청이 200임" case_key "다른 /64" 2001:db8:1:2::1 2001:db8:1:3::1 200
run_test "상위 8바이트에 0x0d와 0x0a가 있는 동일한 /64 주소는 한 키를 공유함" case_key "0x0d 0x0a 상위" 2001:db8:a0a::1 2001:db8:a0a:0:1:2:3:4 429
run_test "하위 8바이트에 0x0a와 0x0d가 있는 동일한 /64 주소는 한 키를 공유함" case_key "0x0a 0x0d 하위" 2001:db8:1:2::a 2001:db8:1:2::a0d 429
run_test "상위 8바이트 마지막이 0x0a인 동일한 /64 주소는 한 키를 공유함" case_key "마지막 0x0a" 2001:db8:1:a0a::1 2001:db8:1:a0a::2 429
run_test "0x0a가 들어 있는 다른 /64 주소는 키가 달라 두 번째 요청이 200임" case_key "0x0a 다른 /64" 2001:db8:a0a::1 2001:db8:a0b::1 200
run_test "동일한 IPv4 주소는 한 키를 공유해 두 번째 요청이 429임" case_key "동일한 IPv4" 192.0.2.10 192.0.2.10 429
run_test "다른 IPv4 주소는 /64 접기와 무관하게 키가 달라 두 번째 요청이 200임" case_key "다른 IPv4" 192.0.2.10 192.0.2.11 200
run_test "IPv4 주소와 IPv6 주소는 키가 달라 두 번째 요청이 200임" case_key "IPv4와 IPv6" 192.0.2.10 2001:db8:1:2::1 200

finish_tests
