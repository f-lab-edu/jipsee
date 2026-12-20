// infra/jenkins/common.groovy, Jenkinsfile, Jenkinsfile.buildingRegister 테스트, 사용법: groovy -cp stubs jenkinsfile.test.groovy <infra/jenkins 경로>
// Jenkins 단계(sh, catchError 등)는 대체 함수로 주입, 종료 코드별 빌드 결과와 알림 호출을 확인

void check(Map state, String name, Object expected, Object actual) {
  state.total++
  if (expected == actual) { println "  ok   - ${name}"; return }
  state.failures++
  println "  FAIL - ${name}\n         기대: ${expected}\n         실제: ${actual}"
}

// 대체 단계를 주입한 스크립트 인스턴스 생성
// docker run은 exitCode를 반환, 알림 sh 호출은 그때의 환경 변수를 alerts에 기록, 날짜 조회 sh는 day를 반환
// checkout과 load 호출 순서는 calls에 기록, load는 common.groovy를 같은 대체 단계로 파싱해 실행
Map load(int exitCode, String fileContent = 'IMAGE_TAG=abc123\n', int day = 3) {
  Map ctx = [build: [description: '', result: null], alerts: [], calls: []]
  List envStack = []
  Binding binding = new Binding([currentBuild: ctx.build])
  binding.setVariable('pipeline', { Closure c -> })
  binding.setVariable('echo', { String s -> })
  binding.setVariable('error', { String s -> throw new RuntimeException(s) })
  binding.setVariable('fileExists', { String f -> true })
  binding.setVariable('readFile', { String f -> fileContent })
  binding.setVariable('timeout', { Map m, Closure c -> c() })
  binding.setVariable('withEnv', { List vars, Closure c ->
    envStack << vars.collectEntries { String v -> [v.substring(0, v.indexOf('=')), v.substring(v.indexOf('=') + 1)] }
    try { c() } finally { envStack.removeLast() }
  })
  binding.setVariable('catchError', { Map m, Closure c ->
    try { c() } catch (Throwable e) { ctx.build.result = m.buildResult }
  })
  binding.setVariable('scm', 'scm')
  binding.setVariable('checkout', { Object o -> ctx.calls << 'checkout' })
  binding.setVariable('sh', { Map m ->
    if (m.returnStdout) { return "${String.format('%02d', day)}\n" }
    if (m.script.contains('docker run')) { return exitCode }
    if (m.script.contains('ALERT_JOB')) { ctx.alerts << envStack.collectEntries { it } }
    return 0
  })
  GroovyShell shell = new GroovyShell(binding)
  binding.setVariable('load', { String path ->
    ctx.calls << "load ${path}"
    shell.parse(new File(args[0], new File(path).name)).run()
  })
  ctx.script = shell.parse(new File(args[0], 'common.groovy')).run()
  ctx.shell = shell
  return ctx
}

Map loadPipeline(String name, int exitCode, int day = 3) {
  Map ctx = load(exitCode, 'IMAGE_TAG=abc123\n', day)
  ctx.pipeline = ctx.shell.parse(new File(args[0], name))
  return ctx
}

Map state = [failures: 0, total: 0]

// 종료 코드별 결과 변환
[[0, 'SUCCESS'], [75, 'UNSTABLE'], [143, 'ABORTED'], [137, 'ABORTED'], [1, 'FAILURE'], [2, 'FAILURE'], [125, 'FAILURE']].each { code, result ->
  check(state, "일반 Job 종료 코드 ${code} 결과 ${result}", result, load(0).script.mapResult('dailyRentCollectJob', code))
}

Map ctx = load(0)
check(state, '초기 적재 Job 종료 코드 75 결과 SUCCESS', 'SUCCESS', ctx.script.mapResult('initialRentLoadJob', 75))
check(state, '초기 적재 Job 종료 코드 75 설명 한도 도달 안내', 'initialRentLoadJob: 한도 도달, 내일 이어감\n', ctx.build.description)

// runJob 전체 흐름, 빌드 결과와 알림
[[0, null, false], [75, 'UNSTABLE', true], [143, 'ABORTED', true], [137, 'ABORTED', true], [1, 'FAILURE', true], [125, 'FAILURE', true]].each { code, buildResult, alerted ->
  ctx = load(code)
  ctx.script.runJob('dailyRentCollectJob', 30)
  check(state, "runJob 종료 코드 ${code} 빌드 결과", buildResult, ctx.build.result)
  check(state, "runJob 종료 코드 ${code} 알림 ${alerted ? '전송' : '없음'}", alerted, !ctx.alerts.isEmpty())
  if (alerted) {
    check(state, "runJob 종료 코드 ${code} 알림 내용", [job: 'dailyRentCollectJob', result: buildResult, code: "${code}"],
      [job: ctx.alerts[0].ALERT_JOB, result: ctx.alerts[0].ALERT_RESULT, code: ctx.alerts[0].ALERT_CODE])
  }
}

ctx = load(75)
ctx.script.runJob('initialSaleLoadJob', 60)
check(state, 'runJob 초기 적재 Job 종료 코드 75 빌드 결과 변경 없음', null, ctx.build.result)
check(state, 'runJob 초기 적재 Job 종료 코드 75 알림 없음', true, ctx.alerts.isEmpty())

ctx = load(75)
check(state, '월간 Job 종료 코드 75 결과 SUCCESS', 'SUCCESS', ctx.script.mapResult('monthlyBuildingRegisterJob', 75))
check(state, '월간 Job 종료 코드 75 설명 한도 도달 안내', 'monthlyBuildingRegisterJob: 한도 도달, 내일 이어감\n', ctx.build.description)

['Jenkinsfile', 'Jenkinsfile.buildingRegister'].each { String name ->
  ctx = loadPipeline(name, 0)
  ctx.pipeline.prepare()
  check(state, "${name}은 checkout scm 뒤에 common.groovy를 load", ['checkout', 'load infra/jenkins/common.groovy'], ctx.calls)
  check(state, "${name}의 options에 skipDefaultCheckout은 한 번만 선언", 1, new File(args[0], name).text.count('skipDefaultCheckout()'))
}

[[1, 75, null, false], [3, 75, null, false], [7, 75, 'FAILURE', true], [7, 0, null, false], [7, 1, 'FAILURE', true]].each { day, code, buildResult, alerted ->
  ctx = loadPipeline('Jenkinsfile.buildingRegister', code, day)
  ctx.pipeline.prepare()
  ctx.pipeline.runMonthly()
  check(state, "월간 ${day}일 종료 코드 ${code} 빌드 결과", buildResult, ctx.build.result)
  check(state, "월간 ${day}일 종료 코드 ${code} 알림 ${alerted ? '전송' : '없음'}", alerted, !ctx.alerts.isEmpty())
}

ctx = loadPipeline('Jenkinsfile.buildingRegister', 75, 7)
ctx.pipeline.prepare()
ctx.pipeline.runMonthly()
check(state, '월간 7일 종료 코드 75 알림 내용', [job: 'monthlyBuildingRegisterJob', result: 'FAILURE', code: '75'],
  [job: ctx.alerts[0]?.ALERT_JOB, result: ctx.alerts[0]?.ALERT_RESULT, code: ctx.alerts[0]?.ALERT_CODE])

ctx = load(0, '')
ctx.script.runJob('dailyRentCollectJob', 30)
check(state, 'runJob 이미지 태그 없음 빌드 결과 FAILURE', 'FAILURE', ctx.build.result)
check(state, 'runJob 이미지 태그 없음 알림 종료 코드 null', [result: 'FAILURE', code: 'null'],
  [result: ctx.alerts[0]?.ALERT_RESULT, code: ctx.alerts[0]?.ALERT_CODE])

println "  검사 ${state.total}개 중 실패 ${state.failures}개"
System.exit(state.failures == 0 ? 0 : 1)
