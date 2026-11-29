#!/usr/bin/env bash
# infra/remote-deploy.sh 테스트
# shellcheck disable=SC1091,SC2034
# shellcheck source=lib.sh
source "$(dirname "${BASH_SOURCE[0]}")/lib.sh"
# shellcheck source=deploy-cases.sh
source "$TESTS_DIR/deploy-cases.sh"

SCRIPT=$INFRA_DIR/remote-deploy.sh
SERVICE=app
REPOS=(ghcr.io/f-lab-edu/jipsee-backend ghcr.io/f-lab-edu/jipsee-batch)

run_common_deploy_cases
run_test "배포 성공 후 7일 지난 deploy-failed 로그만 삭제" case_failed_log_cleanup

finish_tests
