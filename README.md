# 함개 (HAMGAE) Backend

[![CI](https://github.com/hahmgae/hahmgae-BE/actions/workflows/ci.yml/badge.svg)](https://github.com/hahmgae/hahmgae-BE/actions/workflows/ci.yml)
[![Deploy](https://github.com/hahmgae/hahmgae-BE/actions/workflows/deploy.yml/badge.svg)](https://github.com/hahmgae/hahmgae-BE/actions/workflows/deploy.yml)

반려견과 보호자가 **우리 강아지에게 맞는 산책길을 추천받고, 함께 걷고, 걸은 길을 공유하는** 산책 서비스 함개의 백엔드 저장소입니다.

| | 주소 |
|---|---|
| 서비스 | https://hahmgae.store |
| API 서버 | https://api.hahmgae.store |
| API 문서 (Swagger) | https://api.hahmgae.store/swagger-ui/index.html |
| 프론트엔드 저장소 | https://github.com/hahmgae/hahmgae-FE |

<br>

## 주요 기능

| 기능 | 설명 |
|---|---|
| **멍지도 (산책 유형 추천)** | 킁킁길(풀숲·녹지) · 사뿐길(평지) · 든든길(편의시설) 유형별로 공개 코스를 추천하고, 재추천 시 직전 코스를 제외 |
| **산책 3가지 모드** | 일반 산책 / 멍지도 산책 / 코스 따라 걷기 |
| **실시간 GPS 기록** | 좌표를 받아 이동 거리·활동 시간·속도를 계산하고, 오차 큰 좌표와 튀는 좌표를 자동 제외 |
| **코스 안내** | 시작점 도착 판정(20m), 경로 이탈 감지(30m), 진행률 계산 |
| **산책 상태 관리** | 진행 → 일시정지·재개 → 종료 확인 → 완료 / 취소, 앱 재실행 시 진행 중 산책 복구 |
| **발자국 코스 공유** | 산책 결과에 이름을 붙여 저장하면 걸은 경로가 코스로 만들어지고, 공개 시 다른 사용자가 따라 걸을 수 있음 |
| **커뮤니티 피드** | 공유 코스 최신순·인기순 피드(커서 무한 스크롤), 좋아요, 별점 평가 |
| **마이페이지** | 반려견 정보 수정, 산책 통계(횟수·거리·시간), 좋아요한 코스 목록 |

<br>

## 아키텍처

```mermaid
flowchart LR
    U[사용자 브라우저] -->|화면| V[Vercel<br/>hahmgae.store]
    U -->|HTTPS API| C

    subgraph EC2["AWS EC2 · Docker Compose"]
        C[Caddy<br/>HTTPS 자동 인증서] --> A[Spring Boot<br/>app:8080]
        A --> D[(MySQL 8.4)]
    end

    G[GitHub Actions] -->|main 머지 시 자동 배포| EC2
```

- 외부에 열린 포트는 Caddy(80/443)뿐이고, 앱과 DB는 Docker 내부 네트워크로만 통신합니다.
- Let's Encrypt 인증서는 Caddy가 자동으로 발급·갱신합니다.

<br>

## 기술 스택

| 분류 | 기술 | 선택 이유 |
|---|---|---|
| Language | Java 21 | 최신 LTS, record·switch 패턴으로 DTO와 분기 코드를 간결하게 작성 |
| Framework | Spring Boot 4.2, Spring Data JPA (Hibernate 7) | 도메인 중심 설계와 트랜잭션·락 처리 |
| Database | MySQL 8.4 | 산책·코스·좌표 데이터의 관계형 저장 |
| Auth | Spring Security, JWT (JJWT 0.13), BCrypt | 무상태 토큰 인증 |
| API Docs | springdoc-openapi (Swagger UI) | 프론트엔드와 API 명세 공유 |
| Infra | AWS EC2, Docker Compose, Caddy | 앱·DB·프록시를 한 번에 재현 가능한 배포 |
| CI/CD | GitHub Actions | PR 자동 테스트, main 머지 시 자동 배포·헬스 체크 |

<br>

## 기술적 포인트

### 1. GPS 노이즈 필터링
휴대폰 GPS는 실내·건물 사이에서 수십 미터씩 튀기 때문에 그대로 쓰면 거리가 부풀려집니다.
- 정확도(accuracy)가 30m보다 나쁜 좌표 제외
- 직전 좌표 대비 초속 10m 이상으로 이동한 좌표는 점프로 판단해 제외
- 일시정지 구간을 세그먼트로 나눠, 멈춘 사이의 이동은 거리에서 제외하고 실제로 걸은 시간만 집계
- 유효 좌표가 부족하거나 거리가 0인 산책은 코스 저장 차단 (`422`)

### 2. 코스 따라 걷기 진행률
코스 경로를 누적 거리로 변환한 뒤 현재 위치와 가장 가까운 선분을 찾아 진행률을 계산합니다. 진행 위치는 앞으로만 이동하고 탐색 범위를 제한해서, **같은 길을 왕복하는 코스에서도** 진행률이 뒤로 튀지 않습니다.

### 3. 동시성과 멱등성
- 산책 시작 시 회원 행에 비관적 락(`PESSIMISTIC_WRITE`)을 걸어, 요청이 동시에 와도 진행 중 산책이 2개 생기지 않음 (동시성 통합 테스트로 검증)
- 상태 변경·결과 저장은 세션 행을 잠근 뒤 처리
- 결과 저장, 좋아요 등록·취소는 같은 요청을 여러 번 보내도 결과가 같도록(멱등) 설계

### 4. 커서 기반 페이지네이션
공유 코스 피드와 좋아요 목록은 offset 대신 `(정렬 기준값, id)` 커서를 사용해, 새 코스가 계속 추가돼도 중복·누락 없이 무한 스크롤됩니다. 페이지 크기는 1~50으로 제한합니다.

### 5. 시드 코스 자동 동기화
도봉구 실제 산책로를 지도에서 따라 그려 GeoJSON으로 제작하고(스파이크 좌표 제거, 끊긴 구간 정리 등 보정 포함), 서버 시작 시 DB와 비교해 **바뀐 코스만 갱신**합니다. 좌표를 고쳐도 코스 ID가 유지되어 좋아요·평가 데이터가 깨지지 않습니다.

| 시드 코스 | 유형 | 거리 |
|---|---|---|
| 서울창포원 꽃길 한 바퀴 | 킁킁길 | 약 0.9km |
| 중랑천 둑길 평지 산책 | 사뿐길 | 약 1.3km |
| 도봉산역 편의시설 코스 | 든든길 | 약 1.6km |

### 6. 일관된 API 응답
모든 응답을 `{ success, code, message, data }` 형식으로 통일하고, `ErrorCode`로 에러를 구분합니다 (예: `DUPLICATE_LOGIN_ID`, `LOGIN_FAILED`, `UNPROCESSABLE`).

```json
{ "success": false, "code": "LOGIN_FAILED", "message": "아이디 또는 비밀번호가 올바르지 않아요.", "data": null }
```

### 7. 테스트와 자동화
- 단위 테스트 + 실제 MySQL을 쓰는 통합 테스트(산책 전체 흐름, 동시 시작) — 30개 테스트 클래스, 130여 개 테스트
- PR마다 GitHub Actions가 MySQL 컨테이너를 띄워 전체 테스트 실행
- main 머지 시 테스트 → EC2 배포 → 헬스 체크까지 자동 진행

<br>

## API

전체 명세는 [Swagger UI](https://api.hahmgae.store/swagger-ui/index.html)에서 확인할 수 있습니다. 회원가입·로그인을 제외한 API는 `Authorization: Bearer <token>`이 필요합니다.

| 도메인 | Method | Endpoint | 설명 |
|---|---|---|---|
| 인증 | POST | `/api/v1/auth/signup` | 회원가입 (반려견 정보 포함) |
| | POST | `/api/v1/auth/login` | 로그인, JWT 발급 |
| 마이페이지 | GET | `/api/v1/members/me` | 회원·반려견 정보 |
| | PATCH | `/api/v1/members/me/dog` | 반려견 정보 수정 |
| | GET | `/api/v1/members/me/walk-stats` | 산책 통계 |
| | GET | `/api/v1/members/me/liked-courses` | 좋아요한 코스 목록 |
| 멍지도 | GET | `/api/v1/walk-types` | 산책 유형 카드 |
| | GET | `/api/v1/walk-types/{walkTypeId}/recommended-course` | 유형별 코스 추천 |
| 코스 | GET | `/api/v1/courses` | 공유 코스 피드 (최신순·인기순) |
| | GET | `/api/v1/courses/{courseId}` | 코스 상세 |
| | GET | `/api/v1/courses/{courseId}/route` | 코스 경로 좌표 |
| | GET | `/api/v1/courses/{courseId}/start-point` | 시작점 도착 판정 |
| | PUT / DELETE | `/api/v1/courses/{courseId}/like` | 좋아요 등록·취소 |
| | PUT | `/api/v1/courses/{courseId}/rating` | 별점 평가 |
| 산책 | POST | `/api/v1/walks` | 산책 시작 |
| | GET | `/api/v1/walks/active` | 진행 중 산책 조회 |
| | GET | `/api/v1/walks/{walkId}` | 산책 상태·결과 |
| | POST | `/api/v1/walks/{walkId}/points` | GPS 좌표 전송 |
| | POST | `/api/v1/walks/{walkId}/pause` · `/resume` | 일시정지·재개 |
| | POST | `/api/v1/walks/{walkId}/end-confirm` · `/end-cancel` | 종료 확인·취소 |
| | POST | `/api/v1/walks/{walkId}/complete` | 산책 종료 확정 |
| | POST | `/api/v1/walks/{walkId}/cancel` | 산책 취소 |
| | PUT | `/api/v1/walks/{walkId}/result` | 결과 저장·코스 공유 |

<br>

## 프로젝트 구조

```text
com.hamgae
├── auth            # 회원가입·로그인, JWT 발급
├── member          # 마이페이지, 산책 통계
├── dog             # 반려견 정보
├── recommendation  # 멍지도 산책 유형, 코스 추천
├── course          # 코스·경로 좌표, 시작점 판정
├── walk            # 산책 세션, GPS 처리, 코스 진행률, 결과 저장
├── community       # 공유 코스 피드, 좋아요, 평가
└── global          # 보안·JWT, 공통 응답·예외, 시드 데이터, 설정
```

엔티티는 다른 도메인을 ID로만 참조해 도메인 간 결합을 줄였습니다.

<br>

## 로컬 실행

```bash
cp .env.example .env   # DB_PASSWORD, DB_ROOT_PASSWORD, JWT_SECRET 입력
docker compose up -d --build
```

앱과 MySQL이 함께 실행됩니다. → http://localhost:8080/swagger-ui/index.html

<details>
<summary>IntelliJ + 로컬 MySQL로 실행하기</summary>

<br>

```sql
CREATE DATABASE hamgae DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'hamgae_user'@'localhost' IDENTIFIED BY 'YOUR_PASSWORD';
GRANT ALL PRIVILEGES ON hamgae.* TO 'hamgae_user'@'localhost';
```

Run → Edit Configurations → Environment variables

```text
DB_PASSWORD=본인의 MySQL 비밀번호
JWT_SECRET=32바이트 이상의 임의 문자열
```

`HamgaeBackendApplication`을 실행합니다.

</details>

운영 배포 절차는 [docs/DEPLOY.md](docs/DEPLOY.md)를 참고하세요.

<br>

## 협업

- **브랜치 전략**: `feat/*`, `fix/*`, `chore/*`, `docs/*` → `develop` → `main` (main 머지 시 자동 배포)
- **흐름**: GitHub Issue → 브랜치 → PR(템플릿) → 리뷰 → 머지

| 역할  | 담당                                                        |
|-----|-----------------------------------------------------------|
| 김규린 | 회원·인증, 반려견, 커뮤니티(피드·좋아요·평가), 마이페이지, 시드 코스 제작·보정, 배포·CI/CD |
| 배서연 | 프로젝트 세팅, 산책 세션·GPS 처리, 코스 안내, 멍지도 추천, 산책 결과 저장·취소         |
