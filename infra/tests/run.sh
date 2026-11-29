#!/usr/bin/env bash
# infra 스크립트 테스트 전체 실행, 실패가 하나라도 있으면 종료 코드 1
set -u

dir=$(cd "$(dirname "$0")" && pwd)
ran=0
failed=0

for file in "$dir"/*.test.sh; do
  echo "# $(basename "$file")"
  ran=$((ran + 1))
  bash "$file" || failed=$((failed + 1))
done

echo
echo "테스트 파일 ${ran}개 중 실패 ${failed}개"
[[ "$ran" -gt 0 && "$failed" -eq 0 ]]
