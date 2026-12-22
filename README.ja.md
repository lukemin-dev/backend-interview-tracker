# Backend Interview Tracker

[![CI](https://github.com/lukemin-dev/backend-interview-tracker/actions/workflows/ci.yml/badge.svg)](https://github.com/lukemin-dev/backend-interview-tracker/actions/workflows/ci.yml)

[한국어](./README.md) | [English](./README.en.md) | 日本語

バックエンド面接の質問と答えをまとめて、どのくらい理解できているかを記録するAPIサーバーです。質問がメモアプリや文書に散らばっていたので、一か所で探せるように作りました。

Java 17、Spring Boot 3.2、Spring Data JPAで作りました。DBは標準ではH2、Docker Composeで起動したときはMySQLを使います。

## 起動方法

JDK 17が必要です。

```bash
git clone https://github.com/lukemin-dev/backend-interview-tracker.git
cd backend-interview-tracker
./gradlew bootRun --args='--spring.profiles.active=local'
```

Windowsでは `./gradlew` の代わりに `gradlew.bat` を使います。

サーバーが起動したら、http://localhost:8080/swagger-ui.html でAPIを試せます。`local` プロファイルで起動すると、実行されたSQLがログに出て、http://localhost:8080/h2-console でDBの中身も見られます。JDBC URLは `jdbc:h2:mem:interviewdb`、ユーザー名は `sa`、パスワードは空のままです。

この方法ではデータがメモリ上にあるので、サーバーを止めると消えます。残しておきたいときは、次のようにMySQLで起動します。

### MySQLで起動する

Dockerが必要です。JDKはなくてもかまいません。

```bash
cp .env.example .env   # 最初に起動する前に、.envのパスワードを変えます
docker compose up --build
```

サーバーとMySQLが一緒に起動します。アドレスは上と同じです。質問はDockerのボリュームに保存されるので、`docker compose down` で止めても残ります。質問も消したいときは `docker compose down -v` を使います。

## API

| メソッド | パス | 内容 |
|---|---|---|
| POST | `/api/questions` | 質問の登録 |
| GET | `/api/questions/{id}` | 質問を1件取得 |
| GET | `/api/questions` | 一覧と検索 |
| PUT | `/api/questions/{id}` | 質問の修正 |
| DELETE | `/api/questions/{id}` | 質問の削除 |

一覧には次の条件を付けられます。組み合わせて使うこともできます。

| 名前 | 意味 |
|---|---|
| `keyword` | タイトルか答えに含まれる言葉。大文字と小文字は区別しません |
| `category` | `JAVA`、`SPRING`、`DB`、`NETWORK`、`OS`、`ETC` |
| `status` | `UNKNOWN`（わからない）、`UNCERTAIN`（あいまい）、`MASTERED`（説明できる） |
| `page`、`size` | ページ番号（0から）と1ページの件数（初期値は10） |
| `sort` | 並び順。初期値は `createdAt,desc` |

```bash
# 質問を登録する
curl -X POST http://localhost:8080/api/questions \
  -H "Content-Type: application/json" \
  -d '{
    "title": "JVMとは何ですか？",
    "answer": "Javaのバイトコードを実行する仮想マシンです。",
    "source": "backend-interview-question GitHub",
    "category": "JAVA",
    "status": "UNCERTAIN"
  }'

# Javaの質問のうち、まだあいまいなものだけ見る
curl "http://localhost:8080/api/questions?category=JAVA&status=UNCERTAIN"
```

タイトルと出典は255文字、答えは20,000文字まで書けます。

レスポンスには必ず `success`、`message`、`data` が入ります。必須項目が空のとき、文字数を超えたとき、一覧の条件がまちがっているときは400、質問が見つからないときは404を返し、`message` に理由が入ります。パスに合わないメソッドで呼び出したときは405、`Content-Type` がJSONでないときは415を返します。メッセージは韓国語です。

詳しい形式は[API仕様](./docs/02-design/api-spec.md)と[DBの構造](./docs/01-plan/schema.md)に書いてあります（どちらも韓国語）。

## 作っていてつまずいたところ

**Swaggerが500エラーを返しました。** APIドキュメントのパスを `/api-docs` に変えていたのに、Swaggerの画面は `/v3/api-docs` を見に行っていました。本来は404になるはずが、すべての例外を500に変えるコードのせいで原因がすぐに見えませんでした。パスを元に戻し、存在しないパスには404を返すように直しました。

**`sort` を付けると500になりました。** Swaggerが初期値として `sort=string` を送っていたためです。`page`、`size`、`sort` を別々に受け取るように変え、存在しない項目で並べ替えようとしたら400を返すようにしました。

**コントローラーのテストがJPAの設定とぶつかりました。** `@EnableJpaAuditing` を `JpaConfig` に分けて解決しました。

## テスト

```bash
./gradlew clean test
```

サービスはMockito、コントローラーはMockMvcでテストしています。サーバー全体を起動して、H2に実際に保存するテストもあります。PRを出したときと `main` にプッシュしたときは、GitHub Actionsでも同じテストが動きます。Docker Composeで起動したサーバーを止めてもう一度起動し、質問がMySQLに残っているかも確認します。

## これからやること

- ログインを付けて、人ごとに質問を管理できるようにする
- 検索条件が増えたらQueryDSLに切り替える
