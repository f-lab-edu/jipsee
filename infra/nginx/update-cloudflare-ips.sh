#!/usr/bin/env bash
# Cloudflare IP 대역을 받아 nginx 실제 IP 복원 스니펫 교체
# 대역 형식 검증과 nginx -t 통과 때만 교체하고 교체 뒤 nginx 설정을 다시 읽음
# 하나라도 실패하면 기존 스니펫을 유지하고 종료 코드 1
set -euo pipefail

# cron 기본 PATH에는 /usr/sbin이 없어 nginx 경로를 뒤에 덧붙임
export PATH="$PATH:/usr/local/sbin:/usr/sbin:/sbin"

SNIPPET=${SNIPPET:-/etc/nginx/snippets/jipsee-cloudflare-realip.conf}
V4_URL=https://www.cloudflare.com/ips-v4
V6_URL=https://www.cloudflare.com/ips-v6

OCTET='(25[0-5]|2[0-4][0-9]|1[0-9]{2}|[1-9]?[0-9])'
V4_PATTERN="^${OCTET}(\\.${OCTET}){3}/([0-9]|[12][0-9]|3[0-2])\$"
V6_PATTERN='^[0-9a-fA-F:]*:[0-9a-fA-F:]*/([0-9]|[1-9][0-9]|1[01][0-9]|12[0-8])$'

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

fail() {
  echo "대역 갱신 실패: $1, 기존 스니펫 유지" >&2
  exit 1
}

# fetch_list <url> <형식> <결과 파일>
fetch_list() {
  local url=$1 pattern=$2 out=$3
  curl -fsS --max-time 30 "$url" >"$out.raw" || fail "$url 다운로드"
  tr -d '\r' <"$out.raw" | awk 'NF' >"$out"
  [[ -s "$out" ]] || fail "$url 응답이 비어 있음"
  while IFS= read -r line || [[ -n "$line" ]]; do
    [[ "$line" =~ $pattern ]] || fail "$url 형식이 맞지 않는 줄: $line"
  done <"$out"
}

fetch_list "$V4_URL" "$V4_PATTERN" "$work/v4"
fetch_list "$V6_URL" "$V6_PATTERN" "$work/v6"

{
  echo "# Cloudflare 프록시 뒤에서 실제 클라이언트 IP 복원"
  echo "# 대역은 nginx/update-cloudflare-ips.sh가 주 1회 갱신, 직접 수정하지 않음"
  echo "# 서버 /etc/nginx/snippets에 복사"
  sed 's#^\(.*\)$#set_real_ip_from \1;#' "$work/v4"
  echo
  sed 's#^\(.*\)$#set_real_ip_from \1;#' "$work/v6"
  echo
  echo "real_ip_header CF-Connecting-IP;"
  echo "real_ip_recursive off;"
} >"$work/new.conf"

if [[ -e "$SNIPPET" ]]; then
  cp -p "$SNIPPET" "$work/previous.conf"
fi

cp "$work/new.conf" "$SNIPPET"

if ! nginx -t >"$work/nginx-test.log" 2>&1; then
  if [[ -e "$work/previous.conf" ]]; then
    cp -p "$work/previous.conf" "$SNIPPET"
  else
    rm -f "$SNIPPET"
  fi
  cat "$work/nginx-test.log" >&2
  fail "nginx -t"
fi

nginx -s reload
echo "대역 갱신 완료: IPv4 $(grep -c "" "$work/v4")개, IPv6 $(grep -c "" "$work/v6")개"
