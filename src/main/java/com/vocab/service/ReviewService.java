package com.vocab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vocab.dto.QuizQuestion;
import com.vocab.entity.ReviewLog;
import com.vocab.entity.User;
import com.vocab.entity.Word;
import com.vocab.mapper.UserMapper;
import com.vocab.mapper.WordMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Spaced-repetition scheduling using a simplified SM-2 algorithm.
 * A review is graded again / hard / good / easy (SM-2 quality 2 / 3 / 4 / 5).
 */
@Service
public class ReviewService {

    private static final Logger log = LoggerFactory.getLogger(ReviewService.class);

    private final WordMapper wordMapper;
    private final WordService wordService;
    private final UserMapper userMapper;
    private final StatsService statsService;

    public ReviewService(WordMapper wordMapper, WordService wordService,
                         UserMapper userMapper, StatsService statsService) {
        this.wordMapper = wordMapper;
        this.wordService = wordService;
        this.userMapper = userMapper;
        this.statsService = statsService;
    }

    /** Words due for review today (dueDate <= today), optionally limited to one book. */
    public List<Word> due(Long userId, Long wordbookId, Integer limit) {
        LambdaQueryWrapper<Word> q = new LambdaQueryWrapper<Word>()
                .eq(Word::getUserId, userId)
                .eq(Word::getMastered, 0)
                .le(Word::getDueDate, LocalDate.now())
                .orderByAsc(Word::getDueDate).orderByAsc(Word::getId);
        if (wordbookId != null) q.eq(Word::getWordbookId, wordbookId);
        if (limit != null && limit > 0) q.last("LIMIT " + limit);
        return wordMapper.selectList(q);
    }

    /**
     * Build multiple-choice questions. If wrongOnly, quizzes the mistakes book;
     * otherwise the words due today. Each question has the correct meaning plus up to
     * 3 distractor meanings drawn from the user's other words.
     */
    public List<QuizQuestion> quiz(Long userId, Long wordbookId, boolean wrongOnly, boolean extra, Integer limit) {
        int n = (limit == null || limit <= 0) ? 20 : Math.min(limit, 50);
        List<Word> targets;
        if (wrongOnly) {
            // Mistakes book — always reviewable, no daily cap.
            LambdaQueryWrapper<Word> q = base(userId, wordbookId).eq(Word::getWrong, 1)
                    .orderByAsc(Word::getDueDate).orderByAsc(Word::getId).last("LIMIT " + n);
            targets = wordMapper.selectList(q);
        } else {
            // extra = "one more set" beyond today's target: serve another batch, caps ignored.
            targets = withDailyLimits(userId, wordbookId, n, extra);
        }
        if (targets.isEmpty()) return Collections.emptyList();

        // Distractor pools from the user's words.
        List<Word> pool = wordMapper.selectList(new LambdaQueryWrapper<Word>()
                .eq(Word::getUserId, userId).isNotNull(Word::getMeaning).ne(Word::getMeaning, "")
                .last("LIMIT 800"));
        List<String> meanings = new ArrayList<>();
        List<String> terms = new ArrayList<>();
        for (Word w : pool) {
            String m = shortMeaning(w.getMeaning());
            if (!m.isEmpty() && !meanings.contains(m)) meanings.add(m);
            if (w.getTerm() != null && !terms.contains(w.getTerm())) terms.add(w.getTerm());
        }

        Random rnd = new Random();
        List<QuizQuestion> out = new ArrayList<>();
        for (Word w : targets) {
            String correct = shortMeaning(w.getMeaning());
            out.add(new QuizQuestion(
                    w.getId(), w.getTerm(), w.getPhonetic(), correct,
                    buildOptions(correct, meanings, rnd),
                    buildOptions(w.getTerm(), terms, rnd),
                    w.getExample(),
                    w.getLastReviewedAt() == null));
        }
        return out;
    }

    private LambdaQueryWrapper<Word> base(Long userId, Long wordbookId) {
        // Mastered words have graduated off the curve and are never quizzed again.
        LambdaQueryWrapper<Word> q = new LambdaQueryWrapper<Word>()
                .eq(Word::getUserId, userId)
                .eq(Word::getMastered, 0)
                .isNotNull(Word::getMeaning).ne(Word::getMeaning, "");
        if (wordbookId != null) q.eq(Word::getWordbookId, wordbookId);
        return q;
    }

    /**
     * Due words, respecting the user's daily new/review caps minus what was already done today.
     * When {@code ignoreCaps} is true ("再来一组"), the caps are bypassed and a fresh batch of
     * up to {@code sessionCap} due/new words is served regardless of today's counts.
     */
    private List<Word> withDailyLimits(Long userId, Long wordbookId, int sessionCap, boolean ignoreCaps) {
        User u = userMapper.selectById(userId);
        int newLimit = u == null || u.getDailyNewLimit() == null ? 20 : u.getDailyNewLimit();
        int revLimit = u == null || u.getDailyReviewLimit() == null ? 200 : u.getDailyReviewLimit();
        ReviewLog today = statsService.todayLog(userId);
        int doneNew = today == null ? 0 : today.getNewCount();
        int doneRev = today == null ? 0 : (today.getReviewed() - today.getNewCount());
        int allowNew = ignoreCaps ? sessionCap : Math.max(0, newLimit - doneNew);
        int allowRev = ignoreCaps ? sessionCap : Math.max(0, revLimit - doneRev);

        List<Word> targets = new ArrayList<>();
        LocalDate today0 = LocalDate.now();
        if (allowRev > 0) {
            targets.addAll(wordMapper.selectList(base(userId, wordbookId)
                    .isNotNull(Word::getLastReviewedAt).le(Word::getDueDate, today0)
                    .orderByAsc(Word::getDueDate).orderByAsc(Word::getId)
                    .last("LIMIT " + Math.min(allowRev, sessionCap))));
        }
        if (allowNew > 0 && targets.size() < sessionCap) {
            targets.addAll(wordMapper.selectList(base(userId, wordbookId)
                    .isNull(Word::getLastReviewedAt).le(Word::getDueDate, today0)
                    .orderByAsc(Word::getId)
                    .last("LIMIT " + Math.min(allowNew, sessionCap - targets.size()))));
        }
        return targets;
    }

    /** correct answer + up to 3 distinct distractors from the pool, shuffled. */
    private List<String> buildOptions(String correct, List<String> pool, Random rnd) {
        List<String> shuffled = new ArrayList<>(pool);
        Collections.shuffle(shuffled, rnd);
        List<String> options = new ArrayList<>();
        for (String s : shuffled) {
            if (options.size() >= 3) break;
            if (s != null && !s.equals(correct)) options.add(s);
        }
        options.add(correct);
        Collections.shuffle(options, rnd);
        return options;
    }

    /** Keep only the first 2 senses of a (possibly long) translation, so quiz options stay short. */
    private String shortMeaning(String raw) {
        if (raw == null) return "";
        String[] parts = raw.split("[\\n;；]");
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (String p : parts) {
            String s = p.trim();
            if (s.isEmpty()) continue;
            if (count > 0) sb.append("；");
            sb.append(s);
            if (++count >= 2) break;
        }
        return sb.length() == 0 ? raw.trim() : sb.toString();
    }

    /**
     * Reschedule a word on the classic Ebbinghaus interval ladder.
     * Correct → advance one step (Easy = two); wrong → relearn today.
     * Steps (days): 1, 2, 4, 7, 15, 30, 60, 120.
     */
    private static final int[] LADDER = {1, 2, 4, 7, 15, 30, 60, 120};

    public Word review(Long id, String grade, Long userId) {
        Word w = wordService.requireOwned(id, userId);
        int quality = qualityOf(grade);
        boolean wasNew = w.getLastReviewedAt() == null; // first time ever reviewed

        int reps = w.getReps() == null ? 0 : w.getReps();
        int interval;

        if (quality < 3) {
            // wrong: reset to the start of the curve, due again today
            reps = 0;
            interval = 0;
        } else {
            reps += (quality >= 5) ? 2 : 1;                 // Easy jumps two steps
            int idx = Math.min(reps - 1, LADDER.length - 1);
            interval = LADDER[Math.max(0, idx)];
        }

        w.setReps(reps);
        w.setIntervalDays(interval);
        w.setDueDate(LocalDate.now().plusDays(interval));
        w.setLastReviewedAt(LocalDateTime.now());
        // Mistakes book: a wrong answer adds it, a correct answer clears it.
        if (quality < 3) {
            w.setWrong(1);
            w.setWrongCount((w.getWrongCount() == null ? 0 : w.getWrongCount()) + 1);
        } else {
            w.setWrong(0);
        }
        // Auto-graduate: a correct answer that carries the word to the top of the
        // Ebbinghaus ladder means it's mastered — retire it from future reviews.
        if (quality >= 3 && reps >= LADDER.length) {
            w.setMastered(1);
        }
        wordMapper.updateById(w);
        // Stats/limits are best-effort: a logging failure must never break the grade itself.
        try {
            statsService.record(userId, wasNew, quality >= 3);
        } catch (Exception e) {
            log.warn("Failed to record review stats for user {} — {}", userId, e.getMessage());
        }
        return w;
    }

    /**
     * Manually mark a word as mastered (graduated → never quizzed again), or restore it
     * to the curve. Restoring resets its SRS state so it re-enters as a fresh review.
     */
    public Word setMastered(Long id, boolean mastered, Long userId) {
        Word w = wordService.requireOwned(id, userId);
        if (mastered) {
            w.setMastered(1);
            w.setWrong(0); // a mastered word is no longer a mistake
        } else {
            w.setMastered(0);
            w.setReps(0);
            w.setIntervalDays(0);
            w.setDueDate(LocalDate.now()); // due again today so it re-appears
        }
        wordMapper.updateById(w);
        return w;
    }

    private int qualityOf(String grade) {
        if (grade == null) throw badGrade();
        switch (grade.toLowerCase()) {
            case "again": return 2;
            case "hard": return 3;
            case "good": return 4;
            case "easy": return 5;
            default: throw badGrade();
        }
    }

    private ResponseStatusException badGrade() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "grade must be again|hard|good|easy");
    }
}
