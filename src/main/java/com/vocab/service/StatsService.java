package com.vocab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vocab.entity.ReviewLog;
import com.vocab.entity.Word;
import com.vocab.mapper.ReviewLogMapper;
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

    public StatsService(ReviewLogMapper logMapper, WordMapper wordMapper) {
        this.logMapper = logMapper;
        this.wordMapper = wordMapper;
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

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("streak", streak);
        out.put("todayReviewed", t == null ? 0 : t.getReviewed());
        out.put("todayCorrect", t == null ? 0 : t.getCorrect());
        out.put("total", wordMapper.selectCount(new LambdaQueryWrapper<Word>().eq(Word::getUserId, userId)));
        out.put("learned", wordMapper.selectCount(new LambdaQueryWrapper<Word>()
                .eq(Word::getUserId, userId).isNotNull(Word::getLastReviewedAt)));
        out.put("due", wordMapper.selectCount(new LambdaQueryWrapper<Word>()
                .eq(Word::getUserId, userId).le(Word::getDueDate, today)));
        out.put("mistakes", wordMapper.selectCount(new LambdaQueryWrapper<Word>()
                .eq(Word::getUserId, userId).eq(Word::getWrong, 1)));
        out.put("heatmap", heatmap);
        return out;
    }

    private boolean studied(Map<LocalDate, ReviewLog> byDate, LocalDate day) {
        ReviewLog l = byDate.get(day);
        return l != null && l.getReviewed() != null && l.getReviewed() > 0;
    }
}
