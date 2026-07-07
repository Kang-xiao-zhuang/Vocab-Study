package com.vocab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vocab.entity.Word;
import com.vocab.mapper.WordMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class WordService {

    static final double DEFAULT_EASE = 2.5;

    private final WordMapper wordMapper;
    private final WordbookService wordbookService;
    private final DictService dictService;

    public WordService(WordMapper wordMapper, WordbookService wordbookService, DictService dictService) {
        this.wordMapper = wordMapper;
        this.wordbookService = wordbookService;
        this.dictService = dictService;
    }

    /**
     * Fill missing example sentences for a wordbook, one cursor-paged batch at a time.
     * Words are scanned in id order starting after {@code afterId}; each is advanced past
     * whether or not an example was found, so words with no available example are never retried.
     * The caller loops (passing back {@code lastId}) until {@code done} is true.
     */
    public Map<String, Object> backfillExamples(Long wordbookId, Long afterId, int limit, Long userId) {
        wordbookService.requireOwned(wordbookId, userId);
        int cap = Math.max(1, Math.min(limit <= 0 ? 15 : limit, 40));
        long cursor = afterId == null ? 0 : afterId;
        List<Word> batch = wordMapper.selectList(new LambdaQueryWrapper<Word>()
                .eq(Word::getWordbookId, wordbookId)
                .gt(Word::getId, cursor)
                .and(w -> w.isNull(Word::getExample).or().eq(Word::getExample, ""))
                .orderByAsc(Word::getId)
                .last("LIMIT " + cap));
        int filled = 0;
        long lastId = cursor;
        for (Word w : batch) {
            lastId = w.getId();
            String ex = dictService.fetchExample(w.getTerm());
            if (ex != null && !ex.isEmpty()) {
                w.setExample(ex);
                wordMapper.updateById(w);
                filled++;
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("filled", filled);
        out.put("scanned", batch.size());
        out.put("lastId", lastId);
        out.put("done", batch.size() < cap);
        return out;
    }

    /** All words in a book (owned by the user), newest first. */
    public List<Word> findByWordbook(Long wordbookId, Long userId) {
        wordbookService.requireOwned(wordbookId, userId);
        return wordMapper.selectList(new LambdaQueryWrapper<Word>()
                .eq(Word::getWordbookId, wordbookId)
                .orderByDesc(Word::getId));
    }

    public Word create(Word input, Long userId) {
        String term = input.getTerm() == null ? "" : input.getTerm().trim();
        if (term.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Word is required");
        }
        if (input.getWordbookId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "wordbookId is required");
        }
        wordbookService.requireOwned(input.getWordbookId(), userId);

        Word w = new Word();
        w.setUserId(userId);
        w.setWordbookId(input.getWordbookId());
        w.setTerm(term);
        w.setPhonetic(trimOrNull(input.getPhonetic()));
        w.setMeaning(trimOrNull(input.getMeaning()));
        w.setExample(trimOrNull(input.getExample()));
        w.setTags(trimOrNull(input.getTags()));
        // Fresh SRS state — due immediately so new words appear in today's queue.
        w.setReps(0);
        w.setIntervalDays(0);
        w.setEase(DEFAULT_EASE);
        w.setWrong(0);
        w.setWrongCount(0);
        w.setMastered(0);
        w.setDueDate(LocalDate.now());
        w.setCreatedAt(LocalDateTime.now());
        wordMapper.insert(w);
        return w;
    }

    /** Add many words to a book at once (root/affix family → SRS). Returns how many were added. */
    public int createBatch(Long wordbookId, List<Word> items, Long userId) {
        if (wordbookId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "wordbookId is required");
        }
        wordbookService.requireOwned(wordbookId, userId);
        if (items == null || items.isEmpty()) return 0;
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();
        int n = 0;
        for (Word in : items) {
            String term = in.getTerm() == null ? "" : in.getTerm().trim();
            if (term.isEmpty()) continue;
            Word w = new Word();
            w.setUserId(userId);
            w.setWordbookId(wordbookId);
            w.setTerm(term);
            w.setPhonetic(trimOrNull(in.getPhonetic()));
            w.setMeaning(trimOrNull(in.getMeaning()));
            w.setExample(trimOrNull(in.getExample()));
            w.setTags(trimOrNull(in.getTags()));
            w.setReps(0);
            w.setIntervalDays(0);
            w.setEase(DEFAULT_EASE);
            w.setWrong(0);
            w.setWrongCount(0);
            w.setMastered(0);
            w.setDueDate(today);
            w.setCreatedAt(now);
            wordMapper.insert(w);
            n++;
        }
        return n;
    }

    public Word update(Long id, Word input, Long userId) {
        Word existing = requireOwned(id, userId);
        if (input.getTerm() != null && !input.getTerm().trim().isEmpty()) {
            existing.setTerm(input.getTerm().trim());
        }
        // These may be intentionally cleared, so set whenever provided (non-null).
        if (input.getPhonetic() != null) existing.setPhonetic(trimOrNull(input.getPhonetic()));
        if (input.getMeaning() != null) existing.setMeaning(trimOrNull(input.getMeaning()));
        if (input.getExample() != null) existing.setExample(trimOrNull(input.getExample()));
        if (input.getTags() != null) existing.setTags(trimOrNull(input.getTags()));
        wordMapper.updateById(existing);
        return existing;
    }

    public void delete(Long id, Long userId) {
        requireOwned(id, userId);
        wordMapper.deleteById(id);
    }

    public Word requireOwned(Long id, Long userId) {
        Word w = wordMapper.selectById(id);
        if (w == null || w.getUserId() == null || !w.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Word not found: " + id);
        }
        return w;
    }

    private String trimOrNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
