package com.vocab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vocab.entity.ReviewLog;
import com.vocab.entity.User;
import com.vocab.entity.Word;
import com.vocab.mapper.ReviewLogMapper;
import com.vocab.mapper.UserMapper;
import com.vocab.mapper.WordMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Daily study logging + stats (streak, today's counts, heatmap). */
@Service
public class StatsService {

    private static final int HEATMAP_DAYS = 84; // 12 weeks

    private final ReviewLogMapper logMapper;
    private final WordMapper wordMapper;
    private final UserMapper userMapper;

    public StatsService(ReviewLogMapper logMapper, WordMapper wordMapper, UserMapper userMapper) {
        this.logMapper = logMapper;
        this.wordMapper = wordMapper;
        this.userMapper = userMapper;
    }

    public ReviewLog todayLog(Long userId) {
        return logMapper.selectOne(new LambdaQueryWrapper<ReviewLog>()
                .eq(ReviewLog::getUserId, userId).eq(ReviewLog::getLogDate, LocalDate.now()).last("LIMIT 1"));
    }

    /** Record one graded answer into today's log. */
    public void record(Long userId, boolean wasNew, boolean correct) {
        ReviewLog log = todayLog(userId);
        if (log == null) {
            log = new ReviewLog();
            log.setUserId(userId);
            log.setLogDate(LocalDate.now());
            log.setReviewed(1);
            log.setCorrect(correct ? 1 : 0);
            log.setNewCount(wasNew ? 1 : 0);
            logMapper.insert(log);
        } else {
            log.setReviewed(log.getReviewed() + 1);
            log.setCorrect(log.getCorrect() + (correct ? 1 : 0));
            log.setNewCount(log.getNewCount() + (wasNew ? 1 : 0));
            logMapper.updateById(log);
        }
    }

    public Map<String, Object> stats(Long userId) {
        LocalDate today = LocalDate.now();
        List<ReviewLog> logs = logMapper.selectList(new LambdaQueryWrapper<ReviewLog>()
                .eq(ReviewLog::getUserId, userId)
                .ge(ReviewLog::getLogDate, today.minusDays(HEATMAP_DAYS - 1))
                .orderByAsc(ReviewLog::getLogDate));
        Map<LocalDate, ReviewLog> byDate = new HashMap<>();
        for (ReviewLog l : logs) byDate.put(l.getLogDate(), l);

        // Streak: consecutive days ending today (or yesterday if today not studied yet).
        int streak = 0;
        LocalDate d = studied(byDate, today) ? today : today.minusDays(1);
        while (studied(byDate, d)) { streak++; d = d.minusDays(1); }

        ReviewLog t = byDate.get(today);
        List<Map<String, Object>> heatmap = new ArrayList<>();
        for (int i = HEATMAP_DAYS - 1; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            ReviewLog l = byDate.get(day);
            Map<String, Object> cell = new LinkedHashMap<>();
            cell.put("date", day.toString());
            cell.put("count", l == null ? 0 : l.getReviewed());
            heatmap.add(cell);
        }

        // ===== Today's plan (capped by the user's daily limits, minus what's done) =====
        // These numbers match exactly what a study session will hand out (ReviewService.withDailyLimits),
        // so the home screen, the study session, and "you're done for today" all agree.
        User u = userMapper.selectById(userId);
        int newLimit = u == null || u.getDailyNewLimit() == null ? 20 : u.getDailyNewLimit();
        int revLimit = u == null || u.getDailyReviewLimit() == null ? 200 : u.getDailyReviewLimit();
        int reviewedToday = t == null || t.getReviewed() == null ? 0 : t.getReviewed();
        int newDone = t == null || t.getNewCount() == null ? 0 : t.getNewCount();
        int reviewDone = Math.max(0, reviewedToday - newDone);

        long newAvail = wordMapper.selectCount(new LambdaQueryWrapper<Word>()
                .eq(Word::getUserId, userId).eq(Word::getMastered, 0)
                .isNull(Word::getLastReviewedAt).le(Word::getDueDate, today));
        long reviewAvail = wordMapper.selectCount(new LambdaQueryWrapper<Word>()
                .eq(Word::getUserId, userId).eq(Word::getMastered, 0)
                .isNotNull(Word::getLastReviewedAt).le(Word::getDueDate, today));
        int newRemaining = (int) Math.max(0, Math.min((long) newLimit - newDone, newAvail));
        int reviewRemaining = (int) Math.max(0, Math.min((long) revLimit - reviewDone, reviewAvail));
        long tomorrowDue = wordMapper.selectCount(new LambdaQueryWrapper<Word>()
                .eq(Word::getUserId, userId).eq(Word::getMastered, 0)
                .eq(Word::getDueDate, today.plusDays(1)));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("streak", streak);
        out.put("todayReviewed", reviewedToday);
        out.put("todayCorrect", t == null ? 0 : t.getCorrect());
        out.put("total", wordMapper.selectCount(new LambdaQueryWrapper<Word>().eq(Word::getUserId, userId)));
        out.put("learned", wordMapper.selectCount(new LambdaQueryWrapper<Word>()
                .eq(Word::getUserId, userId).isNotNull(Word::getLastReviewedAt)));
        out.put("due", wordMapper.selectCount(new LambdaQueryWrapper<Word>()
                .eq(Word::getUserId, userId).eq(Word::getMastered, 0).le(Word::getDueDate, today)));
        out.put("mistakes", wordMapper.selectCount(new LambdaQueryWrapper<Word>()
                .eq(Word::getUserId, userId).eq(Word::getWrong, 1)));
        out.put("mastered", wordMapper.selectCount(new LambdaQueryWrapper<Word>()
                .eq(Word::getUserId, userId).eq(Word::getMastered, 1)));
        // Today's plan
        out.put("newDone", newDone);
        out.put("newRemaining", newRemaining);
        out.put("newLimit", newLimit);
        out.put("reviewDone", reviewDone);
        out.put("reviewRemaining", reviewRemaining);
        out.put("reviewLimit", revLimit);
        out.put("todayRemaining", newRemaining + reviewRemaining);
        out.put("tomorrowDue", tomorrowDue);
        out.put("heatmap", heatmap);
        return out;
    }

    private boolean studied(Map<LocalDate, ReviewLog> byDate, LocalDate day) {
        ReviewLog l = byDate.get(day);
        return l != null && l.getReviewed() != null && l.getReviewed() > 0;
    }
}
