package com.vocab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vocab.dto.QuizQuestion;
import com.vocab.entity.ReviewLog;
import com.vocab.entity.User;
import com.vocab.entity.Word;
import com.vocab.mapper.UserMapper;
import com.vocab.mapper.WordMapper;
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
    public List<QuizQuestion> quiz(Long userId, Long wordbookId, boolean wrongOnly, Integer limit) {
        int n = (limit == null || limit <= 0) ? 20 : Math.min(limit, 50);
        List<Word> targets;
        if (wrongOnly) {
            // Mistakes book — always reviewable, no daily cap.
            LambdaQueryWrapper<Word> q = base(userId, wordbookId).eq(Word::getWrong, 1)
                    .orderByAsc(Word::getDueDate).orderByAsc(Word::getId).last("LIMIT " + n);
            targets = wordMapper.selectList(q);
        } else {
            targets = withDailyLimits(userId, wordbookId, n);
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
                    buildOptions(w.getTerm(), terms, rnd)));
        }
        return out;
    }

    private LambdaQueryWrapper<Word> base(Long userId, Long wordbookId) {
        LambdaQueryWrapper<Word> q = new LambdaQueryWrapper<Word>()
                .eq(Word::getUserId, userId)
                .isNotNull(Word::getMeaning).ne(Word::getMeaning, "");
        if (wordbookId != null) q.eq(Word::getWordbookId, wordbookId);
        return q;
    }

    /** Due words, respecting the user's daily new/review caps minus what was already done today. */
    private List<Word> withDailyLimits(Long userId, Long wordbookId, int sessionCap) {
        User u = userMapper.selectById(userId);
        int newLimit = u == null || u.getDailyNewLimit() == null ? 20 : u.getDailyNewLimit();
        int revLimit = u == null || u.getDailyReviewLimit() == null ? 200 : u.getDailyReviewLimit();
        ReviewLog today = statsService.todayLog(userId);
        int doneNew = today == null ? 0 : today.getNewCount();
        int doneRev = today == null ? 0 : (today.getReviewed() - today.getNewCount());
        int allowNew = Math.max(0, newLimit - doneNew);
        int allowRev = Math.max(0, revLimit - doneRev);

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

    /** Apply an SM-2 review grade and reschedule the word. */
    public Word review(Long id, String grade, Long userId) {
        Word w = wordService.requireOwned(id, userId);
        int quality = qualityOf(grade);
        boolean wasNew = w.getLastReviewedAt() == null; // first time ever reviewed

        double ease = w.getEase() == null ? WordService.DEFAULT_EASE : w.getEase();
        int reps = w.getReps() == null ? 0 : w.getReps();
        int interval = w.getIntervalDays() == null ? 0 : w.getIntervalDays();

        if (quality < 3) {
            // Lapse: relearn — reset streak, becomes due again today.
            reps = 0;
            interval = 0;
        } else {
            reps++;
            if (reps == 1) {
                interval = 1;
            } else if (reps == 2) {
                interval = 6;
            } else {
                interval = (int) Math.round(interval * ease);
                if (interval < 1) interval = 1;
            }
            ease = ease + (0.1 - (5 - quality) * (0.08 + (5 - quality) * 0.02));
            if (ease < 1.3) ease = 1.3;
        }

        w.setReps(reps);
        w.setIntervalDays(interval);
        w.setEase(Math.round(ease * 100.0) / 100.0);
        w.setDueDate(LocalDate.now().plusDays(interval));
        w.setLastReviewedAt(LocalDateTime.now());
        // Mistakes book: a wrong answer adds it, a correct answer clears it.
        if (quality < 3) {
            w.setWrong(1);
            w.setWrongCount((w.getWrongCount() == null ? 0 : w.getWrongCount()) + 1);
        } else {
            w.setWrong(0);
        }
        wordMapper.updateById(w);
        statsService.record(userId, wasNew, quality >= 3);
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
