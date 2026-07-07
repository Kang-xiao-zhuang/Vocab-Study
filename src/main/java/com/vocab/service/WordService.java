package com.vocab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vocab.entity.Word;
import com.vocab.mapper.WordMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class WordService {

    static final double DEFAULT_EASE = 2.5;

    private final WordMapper wordMapper;
    private final WordbookService wordbookService;

    public WordService(WordMapper wordMapper, WordbookService wordbookService) {
        this.wordMapper = wordMapper;
        this.wordbookService = wordbookService;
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
