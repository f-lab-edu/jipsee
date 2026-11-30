#!/usr/bin/env bash
# infra/remote-deploy-frontend.sh 테스트
# shellcheck disable=SC1091,SC2034
# shellcheck source=lib.sh
source "$(dirname "${BASH_SOURCE[0]}")/lib.sh"
# shellcheck source=deploy-cases.sh
source "$TESTS_DIR/deploy-cases.sh"

SCRIPT=$INFRA_DIR/remote-deploy-frontend.sh
SERVICE=web
REPOS=(ghcr.io/f-lab-edu/jipsee-frontend)

run_common_deploy_cases

finish_tests
