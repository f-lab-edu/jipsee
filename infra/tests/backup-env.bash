# backup.sh의 고정 경로 /opt/jipsee를 테스트 폴더로 대체, BASH_ENV로 로드
cd() {
  if [[ "${1:-}" == /opt/jipsee ]]; then
    builtin cd "$BACKUP_TEST_ROOT" || return
  else
    builtin cd "$@" || return
  fi
}
