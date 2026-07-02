# Vocab — Spaced-Repetition Vocabulary (Full Stack)

**English** · [中文](README.zh-CN.md)

A mobile-style word-memorization app: **wordbooks + an offline dictionary + SM-2 (Ebbinghaus) spaced repetition + a 4-choice quiz (recognize / reverse / spell) + a mistakes book + streak stats + pronunciation**. JWT auth. Same stack as the sibling `bookkeeping-server` project.

| Folder | Stack |
|--------|-------|
| `vocab-server/`               | Spring Boot 2.7.18 · Java 8 · **MyBatis-Plus** · Spring Security (JWT) · MySQL 5.5 |
| `vocab-server/vocab-vue/`     | Vue 3 + Vite · Pinia · Vue Router · axios · Vitest |

---

## ✨ Features

**Accounts & security**
- Register / login with username + password (BCrypt), stateless **JWT**; login rate-limiting.
- Every user's data is private; the backend derives the user from the token with ownership checks.

**Words & wordbooks**
- 📚 Multiple **wordbooks** (decks), each with word count + due-today count.
- 📝 Words carry **term · phonetic · meaning · example · tags** + full CRUD.
- 🔍 **Auto-fill** from an offline dictionary (**ECDICT**): type a word → fills phonetic + Chinese meaning.
- 📥 **Preset wordbooks**: one-tap generate 四级/六级/考研/高考/中考/雅思/托福/GRE lists (by exam tag, most-common first).
- 🔎 **Word detail** page: full meaning, example, tags, **word forms** (past/plural/…), English definition, SRS state, pronunciation.

**Study (spaced repetition)**
- 🧠 **SM-2** scheduling (the Ebbinghaus forgetting curve): each answer reschedules the word by ease/interval.
- ✅ **4-choice quiz** in three modes: **recognize** (word→meaning) · **reverse** (meaning→word) · **spell** (type the word). Correct auto-advances; wrong shows a Next button.
- ❌ **Mistakes book**: wrong answers are collected; study them on their own, cleared once answered right.
- 🔊 **Pronunciation** via the Web Speech API (auto-plays the word in recognize mode; tap to replay).
- 🎚️ **Daily limits**: cap new words + reviews per day (Anki-style), counted against today's progress.

**Progress**
- 🔥 **Streak** + today's count + accuracy, total/learned/due/mistakes counters, and a **12-week study heatmap**.

**UX**
- 3-tab bottom nav (**Study · Books · Me**); 8 color themes; **English / 中文**; toasts; custom confirm sheet.

---

## 1. Backend — Spring Boot (Java 8 + MySQL 5.5)

### Prerequisites
- JDK **1.8**, Maven 3.6+, MySQL **5.5** on `localhost:3306`.

### Setup
1. **Create the database & tables** (persistence is MyBatis-Plus — there is **no auto-DDL**, so this is required). utf8mb4 charset:
   ```sql
   SOURCE D:/Develop/idea_project/vocab-server/db/init.sql;
   ```
2. *(Optional, powers auto-fill + preset books)* **Import the ECDICT dictionary** — see `db/ecdict.sql`: create the `dict` table, download `ecdict.csv` from [skywind3000/ECDICT](https://github.com/skywind3000/ECDICT), then `LOAD DATA LOCAL INFILE`.
3. Configure DB credentials in `src/main/resources/application.yml` or via env vars `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` (optionally `JWT_SECRET`, ≥32 chars).
4. Run:
   ```bash
   cd vocab-server
   mvn spring-boot:run          # API on http://localhost:8040
   ```

### REST API
All endpoints require `Authorization: Bearer <token>` **except** `/api/auth/**`.

| Group | Method & path | Purpose |
|-------|---------------|---------|
| Auth | `POST /api/auth/register` · `POST /api/auth/login` · `GET /api/auth/me` | → `{ token, id, name }` |
| Wordbooks | `GET/POST /api/wordbooks`, `PUT/DELETE /api/wordbooks/{id}` | CRUD (list carries `total` + `due`) |
|           | `POST /api/wordbooks/preset` | generate a preset book `{ tag, name, limit }` |
| Words | `GET /api/words?wordbookId=`, `GET /api/words/{id}`, `POST /api/words`, `PUT/DELETE /api/words/{id}` | CRUD + detail |
| Dictionary | `GET /api/dict/lookup?term=` | ECDICT lookup (auto-fill) |
| Review | `GET /api/review/due?wordbookId=&limit=` | words due today |
|        | `GET /api/review/quiz?wordbookId=&wrong=&limit=` | quiz questions (`wrong=true` = mistakes book) |
|        | `POST /api/review/{id}?grade=again\|hard\|good\|easy` | grade & reschedule (SM-2) |
| Stats | `GET /api/stats` | streak, today, totals, heatmap |
| Settings | `GET/PUT /api/settings` | daily new / review caps |

### Database tables (all utf8mb4)
- `app_user` — id, name (unique), password (BCrypt), **daily_new_limit**, **daily_review_limit**, created_at
- `wordbook` — id, user_id, name, color, created_at
- `word` — id, user_id, wordbook_id, term, phonetic, meaning, example, tags, **SM-2** (reps, interval_days, ease, due_date, last_reviewed_at), **wrong**, **wrong_count**, created_at · index `(user_id, due_date)`
- `review_log` — id, user_id, log_date, reviewed, correct, new_count · unique `(user_id, log_date)`
- `dict` *(optional, imported from ECDICT)* — word, phonetic, definition, translation, pos, tag, frq, exchange, …

> Notes: `app_user` (not `user`) and `word.term` (not `word`/`text`) avoid MySQL reserved words. Migrations for an existing DB are in the comments of `db/init.sql`.

### Backend structure
```
vocab-server/
├─ pom.xml
├─ db/init.sql · db/ecdict.sql
└─ src/main/java/com/vocab/
   ├─ VocabApplication.java            # @EnableScheduling, @MapperScan
   ├─ config/MybatisPlusConfig.java
   ├─ security/                        # JwtService, JwtAuthFilter, SecurityConfig, SecurityUtil, LoginRateLimiter
   ├─ web/GlobalExceptionHandler.java
   ├─ controller/  entity/  mapper/  service/  dto/
```

---

## 2. Frontend — Vue 3 + Vite

### Run
```bash
cd vocab-server/vocab-vue
npm install
npm run dev        # http://localhost:5174 (proxies /api -> :8040, so start the backend first)
npm run build      # production build -> dist/
npm run test       # Vitest
```

### Structure
```
vocab-vue/src/
├─ main.js · App.vue (header + content + tabbar) · style.css (themes + phone frame)
├─ router/index.js            # login / study / books / books-:id / word-:id / me
├─ api.js · i18n.js · theme.js · toast.js · confirm.js
├─ stores/                    # auth, wordbooks, words
├─ views/                     # Login, Wordbooks, Words, WordDetail, Study, Profile
└─ components/                # TabBar, BottomSheet, Toast, ConfirmSheet
```

---

## Typical workflow
1. Start MySQL 5.5 and run `db/init.sql` (creates the `vocab` DB + tables). Optionally import ECDICT (`db/ecdict.sql`).
2. `cd vocab-server && mvn spring-boot:run`
3. `cd vocab-server/vocab-vue && npm install && npm run dev`
4. Open **http://localhost:5174** → register → create/import a wordbook → add words → **Study**.
