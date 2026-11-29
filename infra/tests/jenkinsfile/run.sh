#!/usr/bin/env bash
# Jenkinsfile 테스트를 Groovy 컨테이너에서 실행, 실패하면 종료 코드 1
# docker가 필요해 infra/tests/run.sh에는 포함하지 않음
set -u

dir=$(cd "$(dirname "$0")" && pwd)
repo=$(cd "$dir/../../.." && pwd)

docker run --rm -v "$repo:/repo:ro" -w /repo/infra/tests/jenkinsfile \
  groovy:4.0.33-jdk17 groovy -cp stubs jenkinsfile.test.groovy /repo/infra/jenkins/Jenkinsfile
