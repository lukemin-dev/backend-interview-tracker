# Backend Interview Tracker

[![CI](https://github.com/lukemin-dev/backend-interview-tracker/actions/workflows/ci.yml/badge.svg)](https://github.com/lukemin-dev/backend-interview-tracker/actions/workflows/ci.yml)

한국어 | [English](./README.en.md) | [日本語](./README.ja.md)

백엔드 면접 질문과 답을 모아 두고, 얼마나 아는지 표시해 두는 API 서버입니다. 질문이 노트 앱과 문서에 흩어져 있어서 한곳에서 찾아보려고 만들었습니다.

Java 17, Spring Boot 3.2, Spring Data JPA로 만들었고 DB는 H2를 씁니다.

## 실행

JDK 17이 필요합니다.

```bash
git clone https://github.com/lukemin-dev/backend-interview-tracker.git
cd backend-interview-tracker
./gradlew bootRun --args='--spring.profiles.active=local'
```

Windows에서는 `./gradlew` 대신 `gradlew.bat`을 씁니다.

서버가 켜지면 http://localhost:8080/swagger-ui.html 에서 API를 눌러 볼 수 있습니다. `local` 프로필로 켜면 실행되는 SQL이 로그에 나오고, http://localhost:8080/h2-console 에서 DB도 볼 수 있습니다. JDBC URL은 `jdbc:h2:mem:interviewdb`, 사용자는 `sa`이고 비밀번호는 비워 둡니다.

데이터는 메모리에만 있어서 서버를 끄면 사라집니다.

## API

| 방식 | 주소 | 하는 일 |
|---|---|---|
| POST | `/api/questions` | 질문 등록 |
| GET | `/api/questions/{id}` | 질문 하나 보기 |
| GET | `/api/questions` | 목록 보기, 검색 |
| PUT | `/api/questions/{id}` | 질문 고치기 |
| DELETE | `/api/questions/{id}` | 질문 지우기 |

목록에는 아래 조건을 붙일 수 있습니다. 여러 개를 같이 써도 됩니다.

| 이름 | 뜻 |
|---|---|
| `keyword` | 제목이나 답에 들어 있는 말. 대소문자는 구분하지 않습니다 |
| `category` | `JAVA`, `SPRING`, `DB`, `NETWORK`, `OS`, `ETC` |
| `status` | `UNKNOWN`(모름), `UNCERTAIN`(애매함), `MASTERED`(설명할 수 있음) |
| `page`, `size` | 페이지 번호와 한 번에 볼 개수. 번호는 0부터 시작하고 기본은 10개씩 |
| `sort` | 정렬 기준. 기본은 `createdAt,desc` |

```bash
# 질문 등록
curl -X POST http://localhost:8080/api/questions \
  -H "Content-Type: application/json" \
  -d '{
    "title": "JVM이란 무엇인가요?",
    "answer": "자바 바이트코드를 실행하는 가상 머신입니다.",
    "source": "backend-interview-question GitHub",
    "category": "JAVA",
    "status": "UNCERTAIN"
  }'

# 자바 질문 중 아직 애매한 것만 보기
curl "http://localhost:8080/api/questions?category=JAVA&status=UNCERTAIN"
```

제목과 출처는 255자까지 쓸 수 있습니다.

응답에는 항상 `success`, `message`, `data`가 들어 있습니다. 필수 항목이 비었거나 글자 수를 넘겼거나 목록 조건을 잘못 적으면 400, 없는 질문을 찾으면 404가 오고 `message`에 이유가 나옵니다. 주소에 맞지 않는 방식으로 요청하면 405, `Content-Type`이 JSON이 아니면 415가 옵니다.

요청과 응답 형식은 [API 명세](./docs/02-design/api-spec.md)에, 저장하는 항목은 [DB 구조](./docs/01-plan/schema.md)에 적어 뒀습니다.

## 만들면서 막혔던 것

**Swagger가 500 오류를 냈습니다.** API 문서 주소를 `/api-docs`로 바꿔 놓았는데 Swagger 화면은 `/v3/api-docs`를 찾고 있었습니다. 원래는 404가 나와야 하지만, 모든 예외를 500으로 바꾸던 코드 때문에 원인이 바로 보이지 않았습니다. 주소를 되돌리고, 없는 주소에는 404로 답하게 고쳤습니다.

**`sort`를 넣으면 500이 났습니다.** Swagger가 기본값으로 `sort=string`을 보내고 있었습니다. `page`, `size`, `sort`를 따로 받게 바꾸고, 없는 항목으로 정렬하면 400으로 답하게 했습니다.

**컨트롤러 테스트가 JPA 설정과 부딪혔습니다.** `@EnableJpaAuditing`을 `JpaConfig`로 따로 빼서 해결했습니다.

## 테스트

```bash
./gradlew clean test
```

서비스는 Mockito로, 컨트롤러는 MockMvc로 테스트합니다. 서버 전체를 띄우고 H2에 실제로 저장해 보는 테스트도 있습니다. PR을 열거나 `main`에 올리면 GitHub Actions에서도 같은 테스트가 돌아갑니다.

## 앞으로 할 것

- MySQL로 바꾸고 Docker Compose로 같이 띄우기
- 로그인을 붙여 사람마다 질문을 따로 관리하기
- 검색 조건이 늘어나면 QueryDSL로 바꾸기
