# 背单词 — 记忆曲线单词软件(全栈)

[English](README.md) · **中文**

一个手机样式的背单词应用:**单词本 + 离线词典 + SM-2(艾宾浩斯)记忆曲线 + 四选一测验(看词选义 / 看义选词 / 拼写)+ 错题本 + 打卡统计 + 发音朗读**。JWT 鉴权。技术栈与姊妹项目 `bookkeeping-server` 保持一致。

| 目录 | 技术栈 |
|------|--------|
| `vocab-server/`               | Spring Boot 2.7.18 · Java 8 · **MyBatis-Plus** · Spring Security(JWT)· MySQL 5.5 |
| `vocab-server/vocab-vue/`     | Vue 3 + Vite · Pinia · Vue Router · axios · Vitest |

---

## ✨ 功能

**账号与安全**
- 用户名 + 密码注册/登录(BCrypt),无状态 **JWT**;登录失败限流。
- 每个用户数据隔离,后端从 token 解析用户并做归属校验。

**单词与单词本**
- 📚 支持多个**单词本**(deck),每本显示词数 + 今日待复习数。
- 📝 单词含 **单词 · 音标 · 释义 · 例句 · 标签**,完整增删改查。
- 🔍 **自动填充**(离线词典 **ECDICT**):输入单词 → 自动带出音标 + 中文释义。
- 📥 **预置单词本**:一键生成 四级/六级/考研/高考/中考/雅思/托福/GRE(按考试标签、词频优先)。
- 🔎 **单词详情页**:完整释义、例句、标签、**词形变化**(过去式/复数等)、英文释义、SRS 状态、发音。

**学习(间隔重复)**
- 🧠 **SM-2** 调度(艾宾浩斯遗忘曲线):每次作答按熟练度/间隔重新安排下次复习。
- ✅ **四选一测验**三种题型:**看词选义** · **看义选词** · **拼写**(键入单词)。答对自动切题,答错出「下一题」。
- ❌ **错题本**:答错自动收集,可单独复习,答对后自动移出。
- 🔊 **发音朗读**(Web Speech API):看词选义时自动朗读,点喇叭可重播。
- 🎚️ **每日上限**:每天新词 + 复习数量封顶(Anki 式),按当天已学量扣减。

**进度**
- 🔥 **连续打卡** + 今日学习数 + 正确率,总词/已学/待复习/错题计数,以及 **12 周学习热力图**。

**体验**
- 底部 3 标签(**学习 · 单词本 · 我的**);8 套主题;**中 / 英文**;Toast 提示;自定义确认弹窗。

---

## 1. 后端 — Spring Boot(Java 8 + MySQL 5.5)

### 前置条件
- JDK **1.8**、Maven 3.6+、MySQL **5.5**(`localhost:3306`)。

### 初始化
1. **建库建表**(持久层是 MyBatis-Plus,**没有自动建表**,此步必做),utf8mb4:
   ```sql
   SOURCE D:/Develop/idea_project/vocab-server/db/init.sql;
   ```
2. *(可选,支撑自动填充 + 预置单词本)* **导入 ECDICT 词典** —— 见 `db/ecdict.sql`:建 `dict` 表,从 [skywind3000/ECDICT](https://github.com/skywind3000/ECDICT) 下载 `ecdict.csv`,再 `LOAD DATA LOCAL INFILE` 导入。
3. 配置数据库账号密码:改 `src/main/resources/application.yml`,或设环境变量 `DB_URL` / `DB_USERNAME` / `DB_PASSWORD`(生产可另设 `JWT_SECRET`,≥32 字符)。
4. 启动:
   ```bash
   cd vocab-server
   mvn spring-boot:run          # API 在 http://localhost:8040
   ```

### REST API
除 `/api/auth/**` 外,所有接口都需请求头 `Authorization: Bearer <token>`。

| 分组 | 方法与路径 | 说明 |
|------|-----------|------|
| 鉴权 | `POST /api/auth/register` · `POST /api/auth/login` · `GET /api/auth/me` | → `{ token, id, name }` |
| 单词本 | `GET/POST /api/wordbooks`、`PUT/DELETE /api/wordbooks/{id}` | 增删改查(列表带 `total`+`due`) |
|        | `POST /api/wordbooks/preset` | 生成预置单词本 `{ tag, name, limit }` |
| 单词 | `GET /api/words?wordbookId=`、`GET /api/words/{id}`、`POST /api/words`、`PUT/DELETE /api/words/{id}` | 增删改查 + 详情 |
| 词典 | `GET /api/dict/lookup?term=` | ECDICT 查词(自动填充) |
| 复习 | `GET /api/review/due?wordbookId=&limit=` | 今日到期的词 |
|      | `GET /api/review/quiz?wordbookId=&wrong=&limit=` | 测验题(`wrong=true` 即错题本) |
|      | `POST /api/review/{id}?grade=again\|hard\|good\|easy` | 评分并重排(SM-2) |
| 统计 | `GET /api/stats` | 连续天数、今日、总计、热力图 |
| 设置 | `GET/PUT /api/settings` | 每日新词/复习上限 |

### 数据库表(均为 utf8mb4)
- `app_user` — id、name(唯一)、password(BCrypt)、**daily_new_limit**、**daily_review_limit**、created_at
- `wordbook` — id、user_id、name、color、created_at
- `word` — id、user_id、wordbook_id、term、phonetic、meaning、example、tags、**SM-2**(reps、interval_days、ease、due_date、last_reviewed_at)、**wrong**、**wrong_count**、created_at · 索引 `(user_id, due_date)`
- `review_log` — id、user_id、log_date、reviewed、correct、new_count · 唯一键 `(user_id, log_date)`
- `dict`(可选,ECDICT 导入)— word、phonetic、definition、translation、pos、tag、frq、exchange…

> 说明:`app_user`(非 `user`)、`word.term`(非 `word`/`text`)是为避开 MySQL 保留字。已有库的增量迁移见 `db/init.sql` 注释。

### 后端结构
```
vocab-server/
├─ pom.xml
├─ db/init.sql · db/ecdict.sql
└─ src/main/java/com/vocab/
   ├─ VocabApplication.java            # @EnableScheduling, @MapperScan
   ├─ config/MybatisPlusConfig.java
   ├─ security/                        # JwtService、JwtAuthFilter、SecurityConfig、SecurityUtil、LoginRateLimiter
   ├─ web/GlobalExceptionHandler.java
   ├─ controller/  entity/  mapper/  service/  dto/
```

---

## 2. 前端 — Vue 3 + Vite

### 运行
```bash
cd vocab-server/vocab-vue
npm install
npm run dev        # http://localhost:5174(把 /api 代理到 :8040,请先启动后端)
npm run build      # 生产构建 -> dist/
npm run test       # Vitest
```

### 结构
```
vocab-vue/src/
├─ main.js · App.vue(头部 + 内容 + 底栏) · style.css(主题 + 手机框)
├─ router/index.js            # login / study / books / books-:id / word-:id / me
├─ api.js · i18n.js · theme.js · toast.js · confirm.js
├─ stores/                    # auth、wordbooks、words
├─ views/                     # Login、Wordbooks、Words、WordDetail、Study、Profile
└─ components/                # TabBar、BottomSheet、Toast、ConfirmSheet
```

---

## 常规启动流程
1. 启动 MySQL 5.5,运行 `db/init.sql`(建 `vocab` 库和表);可选导入 ECDICT(`db/ecdict.sql`)。
2. `cd vocab-server && mvn spring-boot:run`
3. `cd vocab-server/vocab-vue && npm install && npm run dev`
4. 打开 **http://localhost:5174** → 注册 → 新建/导入单词本 → 添加单词 → 去「学习」。
