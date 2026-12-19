# 함개 백엔드 배포 가이드 (Docker)

앱(Spring Boot)과 MySQL을 Docker Compose로 함께 띄웁니다.
로컬·클라우드 서버 어디서나 같은 방법으로 실행할 수 있습니다.

## 준비물

- Docker / Docker Compose (Docker Desktop 또는 서버의 docker 엔진)
- 이 저장소

## 1. 환경변수 설정

```bash
cp .env.example .env
```

`.env`를 열어 값을 채웁니다. **`.env`는 절대 커밋하지 않습니다.** (.gitignore에 포함)

| 변수 | 설명 |
|---|---|
| `DB_PASSWORD` | MySQL 앱 계정(`hamgae_user`) 비밀번호 |
| `DB_ROOT_PASSWORD` | MySQL root 비밀번호 |
| `JWT_SECRET` | JWT 서명 키, 32자 이상 (`openssl rand -base64 48`로 생성 추천) |
| `CORS_ALLOWED_ORIGINS` | 허용할 프론트 주소, 쉼표로 구분 (예: `https://hamgae.vercel.app,http://localhost:5173`) |
| `APP_PORT` | 호스트에서 열 포트 (기본 8080) |
| `JAVA_OPTS` | JVM 옵션 (기본 `-Xms256m -Xmx512m`) |

## 2. 실행

```bash
docker compose up -d --build
```

- 처음에는 이미지 빌드 때문에 몇 분 걸립니다.
- MySQL이 준비된 뒤 앱이 시작됩니다. (healthcheck)
- 테이블은 JPA가 자동 생성하고, 산책 유형과 시드 코스도 시작할 때 자동으로 들어갑니다.

확인:

```bash
docker compose ps                 # 두 컨테이너가 running / healthy
docker compose logs -f app        # 앱 로그 ("Started HamgaeBackendApplication", "시드 코스 동기화")
```

- Swagger: `http://<서버주소>:<APP_PORT>/swagger-ui/index.html`

## 3. 자주 쓰는 명령

```bash
docker compose logs -f app        # 앱 로그 보기
docker compose restart app        # 앱만 재시작
docker compose down               # 중지 (DB 데이터는 유지)
docker compose down -v            # 중지 + DB 데이터까지 삭제 (주의!)

# 코드 업데이트 후 다시 배포
git pull
docker compose up -d --build app
```

DB에 직접 접속할 때:

```bash
docker compose exec db mysql -u hamgae_user -p hamgae
```

## 4. 서버(클라우드 VM)에 배포할 때

1. 서버에 Docker 설치
2. 저장소 clone → `.env` 작성 (`CORS_ALLOWED_ORIGINS`에 프론트 배포 주소 포함)
3. `docker compose up -d --build`
4. 방화벽/보안그룹에서 `APP_PORT`(또는 80/443) 열기 — **DB 포트(3306)는 열지 않기**
5. HTTPS: 프론트가 https로 배포되면 백엔드도 https여야 합니다.
   Nginx/Caddy 리버스 프록시 + 도메인으로 붙이는 작업은 배포 서버가 정해진 뒤 진행합니다.

## 참고

- 로컬 개발(IntelliJ 실행)은 기존 방식 그대로입니다. `application.yaml`은 바꾸지 않고,
  Docker에서는 `SPRING_DATASOURCE_URL` 등 환경변수로 덮어씁니다.
- 이미지 빌드 시 테스트는 생략합니다(`-x test`). 테스트는 로컬/CI에서 실행하세요.
- 운영에서는 SQL 로그를 끕니다(`SPRING_JPA_SHOW_SQL=false`).

---

# 운영 배포 (AWS EC2 + 도메인 + HTTPS)

```
[Vercel 프론트] ──▶ https://api.<도메인> ──▶ EC2
                                              ├─ caddy (80/443, 인증서 자동)
                                              ├─ app   (내부 8080)
                                              └─ db    (외부 미노출)
```

## 1. EC2 인스턴스 만들기

| 항목 | 설정 |
|---|---|
| 리전 | 서울 (ap-northeast-2) |
| AMI | Ubuntu Server 24.04 LTS |
| 인스턴스 유형 | t3.small (2GB) 권장 / t3.micro(1GB)면 아래 스왑 설정 필수 |
| 키 페어 | 새로 생성 → `.pem` 파일 보관 (커밋 금지) |
| 스토리지 | 20GB gp3 |
| 보안 그룹 | SSH 22 (내 IP만), HTTP 80, HTTPS 443 (0.0.0.0/0) — **3306, 8080은 열지 않음** |

인스턴스를 만든 뒤 **탄력적 IP**를 할당해 인스턴스에 연결합니다. (재시작해도 IP 유지)

## 2. 도메인 연결

도메인 DNS 관리 화면에서 A 레코드를 추가합니다.

| 타입 | 이름 | 값 |
|---|---|---|
| A | `api` | 탄력적 IP |

확인: `nslookup api.<도메인>` 결과가 탄력적 IP와 같아야 합니다. (반영까지 몇 분 걸릴 수 있음)

## 3. 서버 접속 및 Docker 설치

```bash
chmod 400 hamgae-key.pem
ssh -i hamgae-key.pem ubuntu@<탄력적 IP>

# Docker 설치
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker ubuntu
exit   # 다시 접속해야 docker 그룹이 적용됨
```

t3.micro(메모리 1GB)라면 스왑 2GB를 추가합니다.

```bash
sudo fallocate -l 2G /swapfile
sudo chmod 600 /swapfile
sudo mkswap /swapfile
sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
free -h   # Swap 2.0Gi 확인
```

## 4. 배포

```bash
git clone https://github.com/hahmgae/hahmgae-BE.git
cd hahmgae-BE
git checkout develop        # 배포할 브랜치

cp .env.example .env
nano .env
```

`.env` 작성 시:

- `DB_PASSWORD`, `DB_ROOT_PASSWORD`, `JWT_SECRET`은 **로컬과 다른 값으로 새로 생성** (`openssl rand -hex 16`, `openssl rand -base64 48`)
- `CORS_ALLOWED_ORIGINS=https://<vercel 주소>,http://localhost:5173`
- `API_DOMAIN=api.<도메인>`

실행:

```bash
docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d --build
docker compose -f docker-compose.yml -f docker-compose.prod.yml ps
docker compose -f docker-compose.yml -f docker-compose.prod.yml logs -f caddy app
```

- caddy 로그에 `certificate obtained successfully`가 보이면 HTTPS 준비 완료
- 확인: `https://api.<도메인>/swagger-ui/index.html`

> 매번 `-f ... -f ...`를 쓰기 번거로우면 서버의 `.env`에
> `COMPOSE_FILE=docker-compose.yml:docker-compose.prod.yml` 을 추가하면 `docker compose up -d --build`만으로 됩니다.

## 5. 업데이트 배포 (CI/CD)

운영 서버는 **main 브랜치**만 배포합니다.

1. 기능 브랜치 → **develop** PR. PR마다 GitHub Actions `CI`가 MySQL을 띄우고 `./gradlew test`를 실행합니다.
2. 배포할 때 **develop → main** PR을 "Create a merge commit"으로 머지합니다.
3. main에 머지되면 `Deploy` 워크플로가 테스트 → 서버 SSH 접속 → `git pull` → `docker compose up -d --build` → `https://api.hahmgae.store` 응답 확인까지 자동으로 진행합니다.

| 워크플로 | 파일 | 실행 시점 |
|---|---|---|
| CI | `.github/workflows/ci.yml` | develop/main 대상 PR, develop push |
| Deploy | `.github/workflows/deploy.yml` | main push, Actions 탭에서 수동 실행(Run workflow) |

### 최초 설정 (한 번만)

**① 배포 전용 SSH 키 만들기 (서버에서)**

```bash
ssh-keygen -t ed25519 -f ~/.ssh/github_actions -N "" -C "github-actions-deploy"
cat ~/.ssh/github_actions.pub >> ~/.ssh/authorized_keys
cat ~/.ssh/github_actions        # 출력 전체를 복사해 ③의 EC2_SSH_KEY에 등록
rm ~/.ssh/github_actions         # 등록 후 서버에서는 개인키 삭제 (공개키만 남김)
```

**② 비밀번호 로그인이 꺼져 있는지 확인**

```bash
sudo sshd -T | grep -i passwordauthentication   # passwordauthentication no 여야 함
```

**③ GitHub Secrets 등록** (레포 Settings → Secrets and variables → Actions → New repository secret)

| 이름 | 값 |
|---|---|
| `EC2_HOST` | 탄력적 IP |
| `EC2_USER` | `ubuntu` |
| `EC2_SSH_KEY` | ①에서 복사한 개인키 전체 (`-----BEGIN` ~ `END-----` 포함) |

**④ 보안 그룹** — GitHub Actions 러너는 IP가 매번 바뀌므로 SSH(22) 소스를 `0.0.0.0/0`으로 엽니다. 접속은 키 인증으로만 가능합니다.

### 수동 배포 (Actions를 쓸 수 없을 때)

```bash
cd ~/hahmgae-BE
git pull
docker compose up -d --build
```

> 서버에서 추적 중인 파일을 직접 고치면 `git pull --ff-only`가 실패해 자동 배포가 멈춥니다. 서버에서는 `.env` 외의 파일을 수정하지 마세요.

## 6. 프론트 연결

- Vercel 환경변수: `VITE_API_BASE_URL=https://api.<도메인>` → 재배포
- ngrok용 헤더(`ngrok-skip-browser-warning`)는 남아 있어도 동작에 문제 없음

## 문제 해결

| 증상 | 확인 |
|---|---|
| HTTPS 인증서 발급 실패 | DNS A 레코드가 IP를 가리키는지, 보안 그룹 80/443이 열려 있는지 |
| 502 Bad Gateway | app 컨테이너가 떠 있는지 `logs app` 확인 (DB 연결·환경변수 오류) |
| 프론트에서 CORS 에러 | `.env`의 `CORS_ALLOWED_ORIGINS`에 Vercel 주소(https, 끝 `/` 없이) 포함 후 `up -d app` |
| Deploy 워크플로 SSH 실패 | Secrets 값, 보안 그룹 22 소스, `authorized_keys`에 배포 키 등록 여부 |
| Deploy 헬스 체크 실패 | 서버에서 `docker compose logs --tail 100 app` 확인 |
| 메모리 부족으로 앱 종료 | 스왑 설정 확인, `JAVA_OPTS` 낮추기 또는 t3.small로 변경 |

## 비용 주의

- 인스턴스·탄력적 IP(공인 IPv4)·스토리지는 켜져 있는 동안 요금이 발생할 수 있습니다. 프리티어/크레딧 상태를 콘솔에서 확인하세요.
- 데모가 끝나면 인스턴스 중지(또는 종료)와 탄력적 IP 해제를 잊지 마세요.
