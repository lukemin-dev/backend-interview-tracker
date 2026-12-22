# Backend Interview Tracker

[![CI](https://github.com/lukemin-dev/backend-interview-tracker/actions/workflows/ci.yml/badge.svg)](https://github.com/lukemin-dev/backend-interview-tracker/actions/workflows/ci.yml)

[한국어](./README.md) | English | [日本語](./README.ja.md)

An API server where I keep backend interview questions and answers and mark how well I know each one. My questions were scattered across a note app and documents, and I wanted one place to search them.

It's written in Java 17 with Spring Boot 3.2 and Spring Data JPA. It stores data in H2 by default, and in MySQL when you start it with Docker Compose.

## Running it

You need JDK 17.

```bash
git clone https://github.com/lukemin-dev/backend-interview-tracker.git
cd backend-interview-tracker
./gradlew bootRun --args='--spring.profiles.active=local'
```

On Windows, use `gradlew.bat` instead of `./gradlew`.

Once the server is up, you can try the API at http://localhost:8080/swagger-ui.html. With the `local` profile, SQL is printed to the log and you can open the database at http://localhost:8080/h2-console. The JDBC URL is `jdbc:h2:mem:interviewdb`, the user is `sa`, and the password is empty.

Run this way, data lives in memory and is gone when the server stops. To keep it, run with MySQL instead.

### Running with MySQL

You need Docker. You don't need a JDK.

```bash
cp .env.example .env   # change the password in .env before the first start
docker compose up --build
```

The server and MySQL start together, at the same address as above. Questions are stored in a Docker volume, so they're still there after `docker compose down`. To delete them too, use `docker compose down -v`.

## API

| Method | Path | What it does |
|---|---|---|
| POST | `/api/questions` | Add a question |
| GET | `/api/questions/{id}` | Get one question |
| GET | `/api/questions` | List and search |
| PUT | `/api/questions/{id}` | Edit a question |
| DELETE | `/api/questions/{id}` | Delete a question |

The list takes these parameters, and you can combine them.

| Name | Meaning |
|---|---|
| `keyword` | Text in the title or the answer, ignoring case |
| `category` | `JAVA`, `SPRING`, `DB`, `NETWORK`, `OS`, `ETC` |
| `status` | `UNKNOWN` (don't know), `UNCERTAIN` (not sure), `MASTERED` (can explain it) |
| `page`, `size` | Page number, starting at 0, and page size, 10 by default |
| `sort` | Sort order, `createdAt,desc` by default |

```bash
# Add a question
curl -X POST http://localhost:8080/api/questions \
  -H "Content-Type: application/json" \
  -d '{
    "title": "What is the JVM?",
    "answer": "A virtual machine that runs Java bytecode.",
    "source": "backend-interview-question GitHub",
    "category": "JAVA",
    "status": "UNCERTAIN"
  }'

# Java questions I'm still not sure about
curl "http://localhost:8080/api/questions?category=JAVA&status=UNCERTAIN"
```

Titles and sources can be up to 255 characters, and answers up to 20,000.

Every response has `success`, `message`, and `data`. A missing required field, text over the limit, or a bad list parameter returns 400, and a question that doesn't exist returns 404. Using the wrong method for a path returns 405, and a `Content-Type` other than JSON returns 415. The reason is in `message`. Messages are in Korean.

More detail (in Korean): [API spec](./docs/02-design/api-spec.md), [database schema](./docs/01-plan/schema.md).

## Problems I ran into

**Swagger returned a 500.** I had moved the API docs to `/api-docs`, but Swagger UI was still asking for `/v3/api-docs`. That should have been a 404. My catch-all exception handler turned it into a 500, which hid the cause. I moved the path back and made unknown paths return 404.

**Passing `sort` returned a 500.** Swagger was sending `sort=string` by default. I now read `page`, `size`, and `sort` as separate parameters, and an unknown sort field returns 400.

**Controller tests clashed with the JPA setup.** Moving `@EnableJpaAuditing` into its own `JpaConfig` class fixed it.

## Tests

```bash
./gradlew clean test
```

Service tests use Mockito and controller tests use MockMvc. Another set starts the whole server and saves to H2. GitHub Actions runs the same tests on every pull request and push to `main`. It also restarts the Docker Compose setup and checks that a question is still in MySQL.

## Next

- Add login so each person has their own questions
- Move the search to QueryDSL if it needs more filters
