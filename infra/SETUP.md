# 최초 서버 설정

서버 `/opt/jipsee` 기준. 복사 규칙은 [README.md](README.md) 참조

## 1. GitHub

1. `production` 환경 생성, Deployment branches를 `main`으로 제한
2. 시크릿 5개 등록: `VM_HOST`, `VM_USER`, `VM_SSH_KEY`, `VM_SSH_KEY_FRONTEND`, `VM_SSH_HOST_KEY` (`VM_SSH_HOST_KEY`는 `ssh-keyscan -t ed25519 <서버 주소>` 출력)
3. Sentry 등록(선택): 시크릿 `SENTRY_DSN`(브라우저 오류 전송), `SENTRY_AUTH_TOKEN`(소스맵 업로드), 변수 `SENTRY_ORG`, `SENTRY_PROJECT`(Settings > Secrets and variables > Actions의 Repository secrets와 Repository variables, Environment `production`이 아님). `SENTRY_AUTH_TOKEN`, `SENTRY_ORG`, `SENTRY_PROJECT` 중 하나라도 없으면 소스맵 업로드만 건너뛰고 `SENTRY_DSN`이 없으면 Sentry를 초기화하지 않으며 빌드와 배포는 성공함

## 2. 배포 키

1. 로컬에서 생성: `ssh-keygen -t ed25519 -N '' -C jipsee-deploy -f jipsee-deploy`
2. 개인키를 `VM_SSH_KEY`에 등록 후 로컬 삭제
3. 서버 `~/.ssh/authorized_keys`에 추가

```
restrict,command="/opt/jipsee/bin/remote-deploy.sh" ssh-ed25519 AAAA... jipsee-deploy
```

프론트는 별도 키를 같은 방법으로 생성해 개인키를 `VM_SSH_KEY_FRONTEND`에 등록 (`-C jipsee-deploy-frontend`)

```
restrict,command="/opt/jipsee/bin/remote-deploy-frontend.sh" ssh-ed25519 AAAA... jipsee-deploy-frontend
```

## 3. 서버 폴더와 파일

```bash
sudo install -d -o 1000 -g ubuntu -m 775 /var/log/jipsee/app
sudo install -d -m 755 /var/lib/jipsee/fluent-bit
sudo install -d -o 1000 -g 1000 -m 755 /var/lib/jipsee-jenkins
```

1. 저장소 파일을 README의 복사 규칙대로 서버에 복사
2. `chmod 755 bin/remote-deploy.sh bin/remote-deploy-frontend.sh`

## 4. 환경 변수 파일

| 파일              | 변수                                                                                                                                       |
| ----------------- | ------------------------------------------------------------------------------------------------------------------------------------------ |
| `.env`            | `MYSQL_ROOT_PASSWORD`, `DB_USERNAME`, `DB_PASSWORD`, `REDIS_PASSWORD`, `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `OPENROUTER_API_KEY`, `TURNSTILE_SECRET_KEY`, `SENTRY_DSN` (선택), `CHAT_ENABLED` (선택, `true`일 때만 챗봇 질문 전송 사용) |
| `job.env`         | `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `DATA_GO_KR_KEY`, `LAW_OC`                                                                         |
| `frontend/.env`   | `SITE_URL` (`https://jipsee.link`), `API_URL` (`https://api.jipsee.link`), `TURNSTILE_SITE_KEY`, `SENTRY_DSN` (선택) |
| `jenkins/.env`    | `DOCKER_GID` (필수), `ALERT_WEBHOOK_URL` (선택)                                                                                            |
| `monitoring/.env` | `GRAFANA_ADMIN_USER`, `GRAFANA_ADMIN_PASSWORD`, `JIPSEE_ALERT_WEBHOOK_URL`, `LOKI_S3_ENDPOINT`, `LOKI_S3_ACCESS_KEY`, `LOKI_S3_SECRET_KEY` |

- `job.env`: `KEY=값` 형식, 따옴표 없음. `umask 077`로 작성 후 `sudo chown ubuntu:1000 job.env && chmod 640 job.env`
- `jenkins/.env`: `DOCKER_GID`는 `getent group docker | cut -d: -f3`, `chmod 600 jenkins/.env`
- `.env.deploy`는 배포 스크립트가 기록

## 5. DB

```bash
docker compose -f db/compose.yaml --env-file .env up -d mysql redis
docker compose -f db/compose.yaml --env-file .env --profile schema run --rm flyway
```

Redis는 앱보다 먼저 기동

## 6. 앱

1. Actions에서 `deploy-backend`를 `main`으로 수동 실행
2. 첫 배포 후 ghcr 패키지 `jipsee-backend`, `jipsee-batch`의 Manage Actions access에 `f-lab-edu/jipsee` Read 추가
3. 로그 전송 시작

```bash
docker compose --env-file .env --env-file .env.deploy up -d --no-deps fluent-bit
```

## 7. 프론트

1. `frontend/.env` 작성 (`chmod 600`)
2. Actions에서 `deploy-frontend`를 `main`으로 수동 실행
3. 첫 배포 후 ghcr 패키지 `jipsee-frontend`의 Manage Actions access에 `f-lab-edu/jipsee` Read 추가

## 8. Jenkins

```bash
docker compose -f jenkins/compose.yaml build
docker compose -f jenkins/compose.yaml up -d
```

nginx 사이트(10단계) 설정 후 `https://jenkins.jipsee.link/` 접속

1. `docker compose -f jenkins/compose.yaml exec jenkins cat /var/jenkins_home/secrets/initialAdminPassword`로 잠금 해제
2. 관리자 계정 생성, Jenkins URL `https://jenkins.jipsee.link/`
3. `prometheus` 플러그인 설치, Built-In Node executors `1`
4. Pipeline `jipsee-deal-collect` 생성: Git `https://github.com/f-lab-edu/jipsee.git`, 브랜치 `*/main`, Script Path `infra/jenkins/Jenkinsfile`
5. Pipeline `jipsee-building-register` 생성: 4번과 같은 Git과 브랜치, Script Path `infra/jenkins/Jenkinsfile.buildingRegister`
6. 두 Pipeline 모두 Build Now (cron 트리거 등록)

## 9. 모니터링

1. MySQL에 exporter 계정 생성

```sql
CREATE USER 'exporter'@'%' IDENTIFIED BY '<비밀번호>' WITH MAX_USER_CONNECTIONS 3;
GRANT PROCESS, REPLICATION CLIENT ON *.* TO 'exporter'@'%';
GRANT SELECT ON performance_schema.* TO 'exporter'@'%';
```

2. `monitoring/exporter.my.cnf` 작성

```
[client]
user=exporter
password=<비밀번호>
host=mysql
port=3306
```

3. 권한 설정과 시작

```bash
chmod 600 monitoring/exporter.my.cnf && sudo chown 65534:65534 monitoring/exporter.my.cnf
docker compose -f monitoring/compose.yaml --env-file monitoring/.env up -d
```

## 10. nginx 사이트

README의 nginx 사이트 표의 도메인마다 실행. 인증서 갱신은 `certbot.timer`가 자동 수행. `jipsee.link`는 `-d jipsee.link -d www.jipsee.link`로 한 번에 발급

```bash
sudo certbot certonly --nginx -d <도메인>
sudo cp <파일> /etc/nginx/sites-available/
sudo ln -s /etc/nginx/sites-available/<파일> /etc/nginx/sites-enabled/<파일>
sudo nginx -t && sudo systemctl reload nginx
sudo certbot renew --dry-run
```

## 11. DB 백업

```bash
sudo install -d -o ubuntu -m 700 /opt/jipsee/backup
install -m 700 backup.sh /opt/jipsee/backup/backup.sh
cp backup.env.example /opt/jipsee/backup/backup.env
chmod 600 /opt/jipsee/backup/backup.env
sudo install -o root -g root -m 644 jipsee-backup.cron /etc/cron.d/jipsee-backup
sudo touch /var/log/jipsee-backup.log && sudo chown ubuntu /var/log/jipsee-backup.log
```

- `backup.env`의 `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY` 입력
- 수동 실행으로 확인: `/opt/jipsee/backup/backup.sh`

## 12. Cloudflare

Turnstile 위젯과 DNS 프록시, TLS, 캐시 설정. 키 값은 이 문서와 저장소에 기재하지 않음

1. Turnstile 위젯 등록: Cloudflare 대시보드 Turnstile에서 허용 호스트 `jipsee.link`, `www.jipsee.link`로 위젯 생성
2. 키 등록 위치: 사이트 키는 서버 `frontend/.env`의 `TURNSTILE_SITE_KEY`, 비밀 키는 서버 `.env`의 `TURNSTILE_SECRET_KEY` (두 파일 모두 `chmod 600`)
3. DNS 레코드별 상태

| 레코드 | 상태 |
| --- | --- |
| `jipsee.link`, `www.jipsee.link` | 프록시 |
| `api.jipsee.link`, `grafana.jipsee.link`, `jenkins.jipsee.link` | DNS 전용 |

4. SSL/TLS 암호화 모드: Full (strict)
5. Always Use HTTPS와 Automatic HTTPS Rewrites: 사용 안 함 (리다이렉트는 nginx 80 서버 블록이 수행)
6. 캐시 규칙

| 경로 | 동작 |
| --- | --- |
| `/_next/static/*` | 캐시 |
| `/api/*`, `/oauth2/*`, `/login/oauth2/*`, `/chat*`, `/me`, `/login` | 캐시 우회 |

Cache Everything 사용 금지

7. 전환 순서
   1. 실제 IP 복원 스니펫과 대역 갱신 cron 서버 적용 (README 인프라 파일 절)
   2. `jipsee.link`, `www.jipsee.link` 프록시 전환
   3. 전환 직후 `sudo certbot renew --dry-run` 실행, 4종 인증서(`jipsee.link`, `api.jipsee.link`, `grafana.jipsee.link`, `jenkins.jipsee.link`) 통과 확인
   4. nginx 오류 로그의 클라이언트 IP가 Cloudflare 엣지 IP가 아님을 확인

## 13. Sentry

api와 프론트엔드 오류 수집 설정. 값은 이 문서와 저장소에 기재하지 않음

1. 프로젝트 생성: 조직 생성 시 데이터 지역 US 선택, api용 프로젝트와 프론트엔드용 프로젝트 2개 생성
2. 슬러그 입력: 조직 슬러그와 프론트엔드 프로젝트 슬러그를 GitHub Actions 변수 `SENTRY_ORG`, `SENTRY_PROJECT`로 등록 (Settings > Secrets and variables > Actions > Variables). `SENTRY_PROJECT`는 프론트엔드 프로젝트 슬러그이고 api 프로젝트는 슬러그 대신 자체 DSN으로 연결
3. DSN 확인: 프로젝트 설정의 Client Keys에서 api와 프론트엔드 DSN 확인
4. `SENTRY_AUTH_TOKEN` 발급: Sentry Organization Settings > Developer Settings > Organization Tokens에서 조직 토큰 생성, 조직 토큰의 권한은 `org:ci` 하나이고 소스맵 업로드를 포함함 (https://docs.sentry.io/api/permissions/, https://docs.sentry.io/account/auth-tokens/), 생성 직후에만 값이 표시되므로 바로 5번 등록 위치에 입력
5. 등록 위치
   - 프론트엔드 브라우저 DSN과 소스맵 업로드 토큰: GitHub Actions Repository secrets `SENTRY_DSN`, `SENTRY_AUTH_TOKEN` (Environment `production`이 아님, 1번 절 3항)
   - api DSN: 서버 `.env`의 `SENTRY_DSN`
   - 프론트엔드 서버 DSN: 서버 `frontend/.env`의 `SENTRY_DSN`
6. `SENTRY_AUTH_TOKEN`, `SENTRY_ORG`, `SENTRY_PROJECT` 중 하나라도 없으면 소스맵 업로드만 생략. `SENTRY_DSN`이 없으면 Sentry 초기화 없음

## 14. 운영 적용과 확인

단계마다 한 줄에 기재. 앞선 단계가 끝나기 전에 다음 단계 진행 금지

1. 티켓 5 앞 네 PR 병합: 백엔드, 프론트엔드 A, 프론트엔드 B, 인프라 순서 (백엔드와 프론트엔드 PR 병합 시 각 배포 실행, 인프라 PR 병합은 배포 없음)
2. 티켓 4 백엔드 PR 병합 전: Cloudflare 12번 절 1항과 2항의 Turnstile 위젯 등록과 운영 환경 변수(`OPENROUTER_API_KEY`, `TURNSTILE_SECRET_KEY`, `TURNSTILE_SITE_KEY`, `SENTRY_DSN`) 등록
3. 환경 변수 키 이름 확인 (값은 열람하지 않음): 서버 `/opt/jipsee`에서 실행

```bash
grep -oE '^[A-Z_]+' .env | sort
grep -oE '^[A-Z_]+' frontend/.env | sort
```

   - `.env`에 `OPENROUTER_API_KEY`, `TURNSTILE_SECRET_KEY`, `SENTRY_DSN`, `frontend/.env`에 `TURNSTILE_SITE_KEY`, `SENTRY_DSN` 확인
   - `LAW_OC`는 TC-M3, OpenRouter 연결 호출은 TC-M10에서 확인하므로 제외
4. 머지된 인프라 파일 서버 복사와 적용: README의 복사 규칙과 적용 명령 실행 후 `sudo nginx -t && sudo systemctl reload nginx`. `error_page 429` 변경의 서버 반영은 티켓 5 프론트엔드 B PR 병합과 프론트엔드 배포가 끝난 뒤에만 실행. 반영 뒤 오류 로그에 `limiting requests, dry run` 기록(거부 없음) 확인
5. 티켓 4 프론트엔드 PR 병합 전: Cloudflare 프록시 전환과 GitHub Actions 시크릿 `SENTRY_DSN`, `SENTRY_AUTH_TOKEN`, 변수 `SENTRY_ORG`, `SENTRY_PROJECT` 등록 (12번 절 7항과 13번 절)
6. 티켓 4 프론트엔드 PR 병합 후: 배포 후 확인 (아래 목록)

배포 방법

- `main`의 `backend/**` 변경 시 `deploy-backend`, `frontend/**` 변경 시 `deploy-frontend` 자동 실행. 인프라 파일만 바꾼 PR 병합은 배포 없음. Actions에서 `main`으로 수동 실행 가능

배포 후 확인

| 항목 | 방법과 기대 결과 |
| --- | --- |
| SSE 유지 | 프록시 경유와 비경유로 `curl -N`을 120초 이상 유지, 두 경로 모두 15초 간격 하트비트 도착, 524 응답 없음 |
| 요청 제한 | `limit_req_dry_run` 해제 반영 뒤 허용 목록 밖 주소에서 한도를 넘는 요청은 429 화면, 한도 아래 요청은 200, 429 화면의 다시 시도는 원래 요청한 주소 재요청. 챗봇 질문 전송도 한도 초과 시 429 |
| Turnstile | 챗봇 질문 전송에서 정상 토큰은 통과, 토큰이 없거나 가짜이면 403 `BOT_SUSPECTED`, 확인 위젯은 의심 요청에만 표시 |
| Sentry 테스트 이벤트 | 서버에서 api와 프론트엔드 DSN 환경 변수로 `sentry-cli send-event` 실행, 환경 이름 `production`과 release(api는 이미지 태그, 프론트엔드는 커밋 해시)로 도착, 요청 본문과 사용자 정보 없음 |
| 소스맵 | Sentry 프로젝트 설정의 Source Maps 화면에서 배포한 release의 업로드 확인 |
| Jenkins | `jipsee-deal-collect`(매일 04:00 KST, `dailyLawCollectJob` Stage 포함)와 `jipsee-building-register`(매월 1일부터 7일까지 매일 05:00 KST) 등록 확인 |
