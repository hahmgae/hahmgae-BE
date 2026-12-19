# 함개 (HAMGAE) Backend

반려견과 보호자를 위한 산책 서비스 함개의 백엔드 저장소입니다.

## Tech Stack

- Java 21
- Spring Boot 4.2.0
- Gradle (Groovy)
- Spring Data JPA
- MySQL
- Lombok
- Swagger (OpenAPI)

## Local Development

### 1. MySQL 설정

```sql
CREATE DATABASE hamgae
DEFAULT CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

CREATE USER 'hamgae_user'@'localhost'
IDENTIFIED BY 'YOUR_PASSWORD';

GRANT ALL PRIVILEGES ON hamgae.*
TO 'hamgae_user'@'localhost';
```

### 2. 환경변수 설정

IntelliJ IDEA에서 다음 메뉴로 이동합니다.

Run → Edit Configurations → Environment variables

```text
DB_PASSWORD=본인의 MySQL 비밀번호
JWT_SECRET=32자 이상의 임의 문자열
```

### 3. 서버 실행

HamgaeBackendApplication 실행

- Base URL: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui/index.html

### Docker로 실행 (앱 + MySQL)

로컬 MySQL 설치 없이 실행하거나 서버에 배포할 때 사용합니다.

```bash
cp .env.example .env   # 값 채우기
docker compose up -d --build
```

자세한 내용은 [docs/DEPLOY.md](docs/DEPLOY.md) 참고.

## Project Structure

```text
com.hamgae
├── auth
├── community
├── course
├── dog
├── global
│   ├── config
│   ├── exception
│   └── response
├── member
├── recommendation
└── walk
```

## Branch Strategy

- main: 안정적인 코드 관리
- develop: 개발 코드 통합
- feature/*: 기능별 개발

## Development Status

초기 개발 환경 및 공통 설정 구축 완료.