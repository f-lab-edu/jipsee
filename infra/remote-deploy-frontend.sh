#!/usr/bin/env bash
# 운영 서버에서 프론트 이미지 교체
# 표준 입력 3줄: 이미지 태그(커밋 해시), ghcr 사용자 이름, 토큰
# 마지막 줄에 RESULT DEPLOYED, ROLLED_BACK, ROLLBACK_FAILED, FAILED 중 하나를 출력
set -uo pipefail

DEPLOY_DIR=${DEPLOY_DIR:-/opt/jipsee/frontend}
WAIT_TIMEOUT=${WAIT_TIMEOUT:-60}
IMAGE_REPOS=(ghcr.io/f-lab-edu/jipsee-frontend)
HEALTH_URL=http://127.0.0.1:8100/robots.txt
KEEP_IMAGES=3

finish() {
  local result="$1"
  local code="$2"
  echo "RESULT $result"
  exit "$code"
}

fail() {
  echo "ERROR: $1" >&2
  finish FAILED 1
}

# IMAGE_TAG를 비워 DEPLOY_ENV 파일의 값만 쓰게 함, 기본은 .env.deploy
compose() {
  env -u IMAGE_TAG docker compose --env-file .env --env-file "${DEPLOY_ENV:-.env.deploy}" "$@" </dev/null
}

wait_healthy() {
  local end=$((SECONDS + WAIT_TIMEOUT))
  while [[ "$SECONDS" -lt "$end" ]]; do
    if curl -fs --max-time 2 "$HEALTH_URL" >/dev/null 2>&1; then
      return 0
    fi
    sleep 2
  done
  return 1
}

deploy_app() {
  compose up -d --no-deps --wait --wait-timeout "$WAIT_TIMEOUT" web >/dev/null && wait_healthy
}

# 이미지 저장소마다 지금 태그, 직전 태그, 만든 시각이 가장 최근인 나머지를 합쳐 KEEP_IMAGES개만 남기고 지움
remove_old_images() {
  local repo ref prev_tag
  prev_tag=$(sed -n 's/^IMAGE_TAG=//p' .env.deploy.prev 2>/dev/null)
  for repo in "${IMAGE_REPOS[@]}"; do
    docker images "$repo" --format '{{.Repository}}:{{.Tag}}' | grep -v '<none>' |
      while read -r ref; do
        echo "$(docker image inspect -f '{{.Created}}' "$ref") $ref"
      done | sort -r | awk '{print $2}' | grep -vFx -e "$repo:$tag" -e "$repo:$prev_tag" |
      tail -n +"$((KEEP_IMAGES - 1))" |
      while read -r ref; do
        docker rmi "$ref" >/dev/null 2>&1 || true
      done
  done
}

# 1. 입력 검증
read -r -t 30 tag || fail "이미지 태그를 읽지 못함"
read -r -t 30 user || fail "ghcr 사용자 이름을 읽지 못함"
read -r -t 30 token || fail "토큰을 읽지 못함"
[[ $tag =~ ^[0-9a-f]{40}$ ]] || fail "이미지 태그는 40자리 소문자 16진수여야 함"
[[ $user =~ ^[A-Za-z0-9-]{1,39}$ ]] || fail "ghcr 사용자 이름 형식이 틀림"
[[ -n "$token" ]] || fail "토큰이 비어 있음"

# 2. 서버 준비 확인
cd "$DEPLOY_DIR" 2>/dev/null || fail "$DEPLOY_DIR 없음"
for f in .env compose.yaml; do
  [[ -f "$f" ]] || fail "$f 없음"
done
command -v flock >/dev/null || fail "flock 없음"
exec 9>.deploy.lock
flock -n 9|| fail "다른 배포가 실행 중임"

# 3. 이미지 받기, 도커 설정은 임시 폴더만 씀
docker_config=$(mktemp -d) || fail "임시 폴더를 만들지 못함"
trap 'rm -rf "$docker_config"' EXIT
printf '%s' "$token" |
  DOCKER_CONFIG=$docker_config docker login ghcr.io -u "$user" --password-stdin >/dev/null ||
  fail "ghcr 로그인 실패, 토큰 확인"
for repo in "${IMAGE_REPOS[@]}"; do
  DOCKER_CONFIG=$docker_config docker pull "$repo:$tag" >/dev/null ||
    fail "이미지 받기 실패($repo), 토큰 권한과 디스크 확인"
done
DOCKER_CONFIG=$docker_config docker logout ghcr.io >/dev/null 2>&1
unset token

# 4. 교체
if [[ -f .env.deploy ]]; then
  cp .env.deploy .env.deploy.prev || fail ".env.deploy.prev를 쓰지 못함"
else
  rm -f .env.deploy.prev
fi
printf 'IMAGE_TAG=%s\n' "$tag" >.env.deploy.next || fail ".env.deploy.next를 쓰지 못함"

# 새 태그는 .env.deploy.next로 띄우고, 헬스 체크를 통과한 뒤에만 .env.deploy로 바꿈
if DEPLOY_ENV=.env.deploy.next deploy_app; then
  mv .env.deploy.next .env.deploy || fail ".env.deploy를 쓰지 못함"
  remove_old_images
  echo "배포 완료: $tag"
  finish DEPLOYED 0
fi

# 5. 실패 시 로그 출력 후 이전 태그로 복원
echo "--- 웹 로그 마지막 30줄"
DEPLOY_ENV=.env.deploy.next compose logs --no-color --tail 30 web
if [[ -f .env.deploy.prev ]]; then
  rm -f .env.deploy.next
  if deploy_app; then
    finish ROLLED_BACK 1
  fi
  finish ROLLBACK_FAILED 1
fi

# 최초 배포라 되돌릴 대상이 없으면 웹 중지
DEPLOY_ENV=.env.deploy.next compose stop web >/dev/null 2>&1
rm -f .env.deploy.next
finish FAILED 1
