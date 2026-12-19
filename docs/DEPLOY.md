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
