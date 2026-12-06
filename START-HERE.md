# Быстрый запуск новой версии

Это полный проект с регистрацией студентов. Распакуй в **новую папку**, открой её в VS Code. Старый архив из трёх файлов сюда применять не нужно.

В первом терминале из корня проекта:

```bash
bash scripts/start-demo.sh
```

Введи любой пароль от 8 символов. Во втором терминале из корня:

```bash
cd frontend
npm ci
npm run dev
```

Открой http://localhost:5173. Для роли Student используй `student@sdu.edu.kz` и пароль, который только что ввела. Остальные аккаунты перечислены ниже. Демо использует отдельную H2-базу и не меняет твою PostgreSQL. При перезапуске примеры сбрасываются.

Сначала останови старый backend/frontend, если они занимают порты 8080/5173. Для работы с существующей PostgreSQL следуй инструкции `docs/final-local-demo.md`: нужна миграция, а не простая замена трёх файлов интерфейса.

---

# Open the complete student-event version

This ZIP is the full updated project, not the old three-file style patch. Extract it into a NEW folder and open that folder in VS Code. Keep your earlier working folder unchanged.

## Run

Terminal 1, from the project root:

```bash
bash scripts/start-demo.sh
```

Choose a password of at least eight characters. Wait for the backend to start.

Terminal 2, from the same project root:

```bash
cd frontend
npm ci
npm run dev
```

Open http://localhost:5173.

Use the password you chose with:

- student@sdu.edu.kz — general student
- head@sdu.edu.kz — Winx head
- member@sdu.edu.kz — Winx member
- coordinator@sdu.edu.kz — university room staff
- finance@sdu.edu.kz — financial staff
- secondstudent@sdu.edu.kz — optional second student to test a full event
- roboticshead@sdu.edu.kz — another club head

This uses a separate temporary H2 database. Your PostgreSQL data is not touched. Restarting resets demo data. Existing-server port conflicts must be resolved by stopping your earlier backend/frontend before starting another copy.

## What to try

Student sees approved public events from Winx and Robotics, not private or pending activities. Head creates an event with audience, capacity and selected room using Save and request approval. Coordinator decides. Student refreshes, clicks Register. When full, registration closes; cancelling frees a place. No tickets/codes or waiting list. Head sees their own event's participants. Members also see their club's approved private meetings. Changing a room/time requires approval again and closes previous reservations.

The plain interface is retained. Backend permissions enforce these rules even for direct requests. Interviews in university rooms require an approved own-club booking covering their date/time; Online uses no room.

## Tests

```bash
cd backend
bash mvnw clean test
```

58 small test cases across the application; at least four are required. Explain four main scenarios in the defense. Read the current result before presenting. Setup and business explanations: docs/final-local-demo.md and docs/final-review.md. Current diagrams: docs/final-architecture.md.

## Git

Original semester history is preserved on feature/final-platform. Main is unchanged. The connected integration has no write access, so these review changes have not been pushed to GitHub.

After reviewing, publish only the branch from this new project folder:

```bash
git status
git branch --show-current
git push -u origin feature/final-platform
```

Do not force-push or merge main without checking with the team. New commits are AI-assisted; contribution evidence should describe actual work.

For a persistent PostgreSQL run, follow docs/final-local-demo.md and upgrade an existing database with scripts/upgrade-existing-postgres.sql before startup. This is not needed for the H2 demo.

## Показать сохранение в базу

В обычном режиме приложение сохраняет данные в PostgreSQL. Демо-команда выше использует временную H2, поэтому её записи не появятся в PostgreSQL. Для защиты с PostgreSQL смотри docs/final-local-demo.md. В pgAdmin/DBeaver можно открыть Query Tool и выполнить scripts/show-project-data.sql: он показывает встречи, заявки и регистрации. Собственной админ-панели сайта нет.

## Four core tests for the defense

From the repository root:

```bash
bash scripts/test-core.sh
```

This runs exactly four existing cases: successful approval/registration integration, invalid past date, adjacent room times (edge case), and concurrent last-place registration (resilience). The full 58-case suite is still available with `cd backend` then `bash mvnw test`. There are not 58 features to demonstrate.
