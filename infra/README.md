# infra

최초 서버 설정은 [SETUP.md](SETUP.md) 참조

## 구성 요소와 포트

| 서비스          | 역할                                                | 포트                                              |
| --------------- | --------------------------------------------------- | ------------------------------------------------- |
| nginx           | TLS 종단, 역방향 프록시 (호스트 설치)               | 80, 443                                           |
| app             | API                                                 | `127.0.0.1:8090`, 관리(actuator) `127.0.0.1:8082` |
| web             | 프론트 (Next.js, `/opt/jipsee/frontend`)            | `127.0.0.1:8100`                                  |
| batch job       | Jenkins가 실행하는 배치 컨테이너 `jipsee-job-<job>` | 없음                                              |
| mysql           | DB                                                  | `127.0.0.1:3307` (DB 툴은 SSH 터널)               |
| redis           | 로그인 세션, 챗봇 일일 한도 (내부 접속, 비밀번호)   | 없음 (`docker exec`로 `redis-cli`)                |
| flyway          | 스키마 마이그레이션 (수동 실행)                     | 없음                                              |
| fluent-bit      | 앱 로그를 Loki로 전송                               | 내부 2020                                         |
| jenkins         | 배치 스케줄 실행 (매일 04:00 KST)                   | `127.0.0.1:8095`                                  |
| grafana         | 대시보드, 알림                                      | `127.0.0.1:3001`                                  |
| loki            | 로그 저장소 (90일 보관)                             | 내부 3100                                         |
| prometheus      | 지표 수집                                           | 내부 9090                                         |
| node-exporter   | 서버 지표                                           | 내부 9100                                         |
| cadvisor        | 컨테이너 지표                                       | 내부 8080                                         |
| mysqld-exporter | MySQL 지표                                          | 내부 9104                                         |

### nginx 사이트

설정 파일은 서버 `/etc/nginx/sites-available`에 두고 `/etc/nginx/sites-enabled`에 링크

| 도메인                | 파일                        | 업스트림         | 비고                                       |
| --------------------- | --------------------------- | ---------------- | ------------------------------------------ |
| `api.jipsee.link`     | `nginx/jipsee-api.conf`     | `127.0.0.1:8090` | 80에서 443으로 리다이렉트, `/actuator` 404 |
| `jipsee.link`, `www.jipsee.link` | `nginx/jipsee-web.conf` | `127.0.0.1:8100` | `www`는 `jipsee.link`로 301 |
| `jenkins.jipsee.link` | `nginx/jipsee-jenkins.conf` | `127.0.0.1:8095` | `/prometheus/` 404                         |
| `grafana.jipsee.link` | `nginx/jipsee-grafana.conf` | `127.0.0.1:3001` |                                            |

### 챗봇 SSE location

| 도메인 | location | 업스트림 | 포함 파일 |
| --- | --- | --- | --- |
| `jipsee.link` | `= /api/chats/messages` | `127.0.0.1:8100` | `snippets/jipsee-proxy-headers.conf`, `snippets/jipsee-sse.conf` |
| `api.jipsee.link` | `/chats/messages` | `127.0.0.1:8090` | `snippets/jipsee-sse.conf` |

`snippets/jipsee-sse.conf`는 `proxy_http_version 1.1`, `proxy_set_header Connection ''`, `proxy_buffering off`, `proxy_cache off`, `proxy_read_timeout 60s`를 설정함

### 요청 제한

`jipsee.link` 443 서버 블록의 `/`, `= /api/chats/messages`, `/oauth2/`, `/login/oauth2/`에 적용(`nginx/jipsee-web.conf`). `/_next/static/`, 80 서버 블록, `jipsee-api.conf`, grafana, jenkins는 적용하지 않음

| 항목 | 값 |
| --- | --- |
| zone | `jipsee_page`, 크기 `10m`, 키 `$jipsee_limit_key`(`map`이 `$binary_remote_addr`에서 IPv6는 상위 8바이트, IPv4는 4바이트 전체를 선택) |
| 한도 | `rate=10r/s`, `burst=100 nodelay` |
| 거부 | 상태 429, `error_page 429 /too-many-requests`(`limit_req` 없는 `internal` location이 Next.js 429 화면으로 프록시) |
| 시험 모드 | `limit_req_dry_run on`(거부 없이 오류 로그에만 `limiting requests, dry run` 기록, 해제는 관찰 뒤 별도 커밋) |
| IPv6 | /64 단위로 집계(같은 /64의 주소는 한 키를 공유) |

측정 방법: 운영 빌드(`next start`)를 Playwright chromium으로 모바일 390과 데스크톱 1440에서 실행해 홈, 검색(검색 제출 5회 연속, 더 보기 3회), 건물 상세(필터 변경 5회 연속), 정책 화면 3개의 요청 수를 1초와 10초 창으로 집계함(`/_next/static/` 제외, 측정 스크립트는 저장소에 두지 않음)

측정일: 2026-12-20

| 구분 | 1초 창 최대 | 10초 창 최대 |
| --- | --- | --- |
| 문서, BFF, RSC 요청 | 6 | 6 |
| 위 요청과 Next 링크 미리 가져오기 포함 | 61 | 62 |

- 화면 하나를 열 때 문서 요청 1건에 미리 가져오기 요청 5건에서 28건이 붙음
- 한도 안에서 허용되는 최대 요청 수는 1초 창 110(`burst` 100 더하기 `rate` 10), 10초 창 200(`burst` 100 더하기 `rate` 100)이라 측정 최대값을 모두 포함함
- 공유 IP(통신사 NAT, 사무실) 뒤 사용자는 한 키로 합쳐지므로 같은 IP의 동시 사용자가 많으면 한도에 먼저 도달함
- IPv6를 /64로 접으므로 한 가입자가 같은 /64 안에서 주소를 바꿔 한도를 피하는 경로는 막히고, 같은 /64를 쓰는 이용자는 한 키로 합쳐져 한도를 함께 받음
- `map` 정규식은 `(?s)`로 줄바꿈 바이트(0x0a)도 한 글자로 처리함. `infra/tests/limit-req-key.test.sh`가 nginx 컨테이너로 같은 /64와 다른 /64, 0x0a와 0x0d가 들어간 주소, IPv4의 키 공유 여부를 확인함
- 해제 전 관찰: 서버 반영 뒤 오류 로그의 `dry run` 기록 빈도와 대상 주소를 확인하고 정상 이용 주소가 기록되면 값을 다시 정함

## 배포 흐름

### 앱

1. `main`의 `backend/**`, `.github/workflows/deploy-backend.yml` 변경 시 `deploy-backend` 실행 (Actions에서 수동 실행 가능)
2. ARM 러너에서 `api`, `batch` 이미지를 빌드해 ghcr `jipsee-backend`, `jipsee-batch`에 `<커밋 해시>` 태그로 업로드
3. ssh로 `remote-deploy.sh` 실행: 이미지 수신, 앱 교체, `127.0.0.1:8082/actuator/health`가 60초 내 `UP`이 아니면 직전 태그로 롤백
4. 결과 `RESULT DEPLOYED`, `ROLLED_BACK`, `ROLLBACK_FAILED`, `FAILED` (`DEPLOYED` 외에는 워크플로 실패)

### 프론트

1. `main`의 `frontend/**`, `.github/workflows/deploy-frontend.yml` 변경 시 `deploy-frontend` 실행 (Actions에서 수동 실행 가능)
2. ARM 러너에서 이미지를 빌드해 ghcr `jipsee-frontend`에 `<커밋 해시>` 태그로 업로드 (`SITE_URL=https://jipsee.link` 빌드 인자)
3. ssh로 `remote-deploy-frontend.sh` 실행: 이미지 수신, `web` 교체, `127.0.0.1:8100/robots.txt`가 60초 내 응답하지 않으면 직전 태그로 롤백
4. 결과 값은 앱과 동일

### 인프라 파일

머지 후 서버에 직접 복사, 이후 적용 명령 실행

복사 규칙

| 저장소                            | 서버                               |
| --------------------------------- | ---------------------------------- |
| `infra/**`                        | `/opt/jipsee/**` (같은 상대 경로)  |
| `infra/remote-deploy.sh`          | `/opt/jipsee/bin/remote-deploy.sh` |
| `infra/remote-deploy-frontend.sh` | `/opt/jipsee/bin/remote-deploy-frontend.sh` |
| `infra/frontend/compose.yaml`     | `/opt/jipsee/frontend/compose.yaml` |
| `infra/nginx/*.conf`              | `/etc/nginx/sites-available/`      |
| `infra/nginx/snippets/*.conf`     | `/etc/nginx/snippets/`             |
| `infra/nginx/jipsee-cloudflare-ips.cron` | `/etc/cron.d/jipsee-cloudflare-ips` |
| `infra/backup/jipsee-backup.cron` | `/etc/cron.d/jipsee-backup`        |
| `backend/schema/*.sql`            | `/opt/jipsee/db/schema/`           |

복사 제외: `infra/jenkins/Jenkinsfile`, `infra/jenkins/Jenkinsfile.buildingRegister`, `infra/jenkins/common.groovy` (Jenkins가 Git에서 조회), `infra/test/`, `infra/backup/backup.env.example`

적용 명령 (`/opt/jipsee`에서 실행)

| 변경                                         | 명령                                                                                           |
| -------------------------------------------- | ---------------------------------------------------------------------------------------------- |
| `compose.yaml`                               | `docker compose --env-file .env --env-file .env.deploy up -d --no-deps app`                    |
| `fluent-bit/*`                               | `docker compose --env-file .env --env-file .env.deploy restart fluent-bit`                     |
| `db/compose.yaml`                            | `docker compose -f db/compose.yaml --env-file .env up -d mysql redis`                          |
| `db/schema/*.sql`                            | `docker compose -f db/compose.yaml --env-file .env --profile schema run --rm flyway`           |
| `jenkins/compose.yaml`, `jenkins/Dockerfile` | `docker compose -f jenkins/compose.yaml build && docker compose -f jenkins/compose.yaml up -d` |
| `frontend/compose.yaml`                      | `docker compose --env-file .env --env-file .env.deploy up -d --no-deps web` (`/opt/jipsee/frontend`에서 실행)                  |
| `monitoring/**`                              | `docker compose -f monitoring/compose.yaml --env-file monitoring/.env up -d`                   |
| `nginx/*.conf`                               | `sudo nginx -t && sudo systemctl reload nginx`                                                 |
| `nginx/snippets/*.conf`                      | `sudo nginx -t && sudo systemctl reload nginx`                                                 |

## 운영 명령

`/opt/jipsee`에서 실행. 앱 Compose는 `--env-file .env --env-file .env.deploy` 필수

| 작업               | 명령                                                                                                               |
| ------------------ | ------------------------------------------------------------------------------------------------------------------ |
| 앱 상태            | `curl -s http://127.0.0.1:8082/actuator/health`                                                                    |
| 앱 로그            | `docker compose --env-file .env --env-file .env.deploy logs --tail 100 app`, 파일 `/var/log/jipsee/app/jipsee.log` |
| 앱 중지            | `docker compose --env-file .env --env-file .env.deploy stop app`                                                   |
| 앱 시작            | `docker compose --env-file .env --env-file .env.deploy up -d --no-deps app`                                        |
| 수동 롤백          | `cp .env.deploy.prev .env.deploy` 후 앱 시작 명령                                                                  |
| 배포 실패 로그     | `/var/log/jipsee/app/deploy-failed-<커밋 앞 7자리>.log`                                                            |
| Jenkins 상태, 로그 | `docker compose -f jenkins/compose.yaml ps`, `docker compose -f jenkins/compose.yaml logs --tail 100 jenkins`      |
| 배치 컨테이너 확인 | `docker ps --filter name=jipsee-job` (직접 `docker run` 금지, Jenkins 빌드로만 실행)                               |
| 배치 중지          | Jenkins 화면에서 `jipsee-deal-collect`, `jipsee-building-register` Disable Project                                 |
| 프론트 상태, 로그  | `/opt/jipsee/frontend`에서 `curl -I http://127.0.0.1:8100/robots.txt`, `docker compose --env-file .env --env-file .env.deploy logs --tail 100 web` |
| 모니터링 상태      | `docker compose -f monitoring/compose.yaml --env-file monitoring/.env ps`                                          |

`jipsee-deal-collect`를 Disable하면 제한 계정 정리(`restrictedAccountCleanupJob`)도 중지됨

`jipsee-building-register`는 매월 1일부터 7일까지 매일 05:00 KST에 `monthlyBuildingRegisterJob`을 실행함. 공공데이터 일일 한도에 도달하면(종료 코드 75) 알림 없이 성공으로 끝나고 다음 날 같은 달 파라미터로 이어서 수집함. 7일 실행에서도 종료 코드 75이면 알림을 보내고 실패로 끝남

## DB 백업

- 매일 18:40 UTC (03:40 KST) cron 실행, 버킷 `jipsee-db-backup`의 `mysql/`에 최근 7개 보관
- 수동 실행: `/opt/jipsee/backup/backup.sh`
- 로그: `/var/log/jipsee-backup.log`
