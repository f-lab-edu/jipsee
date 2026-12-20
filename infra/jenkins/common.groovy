// Jenkinsfile과 Jenkinsfile.buildingRegister가 checkout scm 뒤 load로 불러오는 공통 함수

// 종료 코드를 Jenkins 결과로 변환
String mapResult(String job, int code) {
  if (code == 0) { return 'SUCCESS' }
  if (code == 75) {
    if (job.startsWith('initial') || job == 'monthlyBuildingRegisterJob') {
      currentBuild.description = (currentBuild.description ?: '') + "${job}: 한도 도달, 내일 이어감\n"
      return 'SUCCESS'
    }
    return 'UNSTABLE'
  }
  if (code == 143 || code == 137) { return 'ABORTED' }
  return 'FAILURE'  // 1, 2, 3, 125-127과 그 밖의 값
}

// 배포된 이미지 태그를 .env.deploy의 IMAGE_TAG 줄에서 읽음. 파일이나 줄이 없으면 빈 문자열
String readTag() {
  String file = '/etc/jipsee/.env.deploy'
  if (!fileExists(file)) { return '' }
  for (String line : readFile(file).split('\n')) {
    if (line.startsWith('IMAGE_TAG=')) { return line.substring('IMAGE_TAG='.length()).trim() }
  }
  return ''
}

// Job 컨테이너를 멈춤. 이미 끝났으면 오류가 나도 무시
void stopJob(String job) {
  sh(returnStatus: true, script: "docker stop -t 60 jipsee-job-${job} >/dev/null 2>&1")
}

// 성공이 아닌 Job을 웹훅으로 알림. ALERT_WEBHOOK_URL은 컨트롤러 환경 변수, 비어 있으면 알림 생략
// 전송 실패는 결과에 반영하지 않음. shebang으로 set -x를 막아 URL이 콘솔에 남지 않음
void alertJob(String job, String result, Integer code) {
  withEnv(["ALERT_JOB=${job}", "ALERT_RESULT=${result}", "ALERT_CODE=${code == null ? 'null' : code}"]) {
    sh(returnStatus: true, script: '''#!/bin/sh
[ -n "$ALERT_WEBHOOK_URL" ] || exit 0
curl -fsS -m 10 -H 'Content-Type: application/json' \\
  -d "{\\"job\\":\\"$ALERT_JOB\\",\\"result\\":\\"$ALERT_RESULT\\",\\"buildUrl\\":\\"$BUILD_URL\\",\\"exitCode\\":$ALERT_CODE,\\"build\\":$BUILD_NUMBER}" \\
  "$ALERT_WEBHOOK_URL" >/dev/null
''')
  }
}

// Job 하나를 실행하고 결과를 스테이지와 빌드에 반영. 성공이 아니면 웹훅으로 알림
// 종료 코드를 얻지 못한 경우(타임아웃, 사용자 중단, 태그 읽기 실패)는 code가 null
def runJob(String job, int minutes) {
  String result = 'SUCCESS'
  Integer code = null
  try {
    catchError(buildResult: 'FAILURE', stageResult: 'FAILURE', catchInterruptions: false) {
      try {
        timeout(time: minutes, unit: 'MINUTES') {
          String tag = readTag()
          if (!tag) { error("${job} .env.deploy의 IMAGE_TAG를 읽지 못함") }
          currentBuild.description = (currentBuild.description ?: '') + "${job}: 이미지 태그 ${tag}\n"
          withEnv(["JOB=${job}", "TAG=${tag}"]) {
            code = sh(returnStatus: true, script: '''docker run --rm --name "jipsee-job-$JOB" \\
  --network jipsee-db --memory 1g --cpus 2 --stop-timeout 60 \\
  --log-opt max-size=10m --log-opt max-file=3 \\
  -e SPRING_PROFILES_ACTIVE=prod \\
  -e SPRING_MAIN_BANNER_MODE=off \\
  -e "JIPSEE_BATCH_RUN_JOB=$JOB" \\
  --env-file /etc/jipsee/job.env \\
  "ghcr.io/f-lab-edu/jipsee-batch:$TAG"
''')
          }
        }
      } catch (org.jenkinsci.plugins.workflow.steps.FlowInterruptedException e) {
        result = 'ABORTED'  // 타임아웃과 사용자 중단
        throw e
      } catch (e) {
        result = 'FAILURE'
        throw e
      } finally {
        stopJob(job)
      }
      result = mapResult(job, code)
      echo "${job} 종료 코드 ${code} 결과 ${result}"
      if (result != 'SUCCESS') {
        catchError(buildResult: result, stageResult: result) { error("${job} 종료 코드 ${code}") }
      }
    }
  } finally {
    if (result != 'SUCCESS') { alertJob(job, result, code) }
  }
  return code
}

return this
