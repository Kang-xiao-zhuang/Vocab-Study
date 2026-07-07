package com.vocab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vocab.dto.WordbookDto;
import com.vocab.entity.DictEntry;
import com.vocab.entity.Word;
import com.vocab.entity.Wordbook;
import com.vocab.mapper.WordMapper;
import com.vocab.mapper.WordbookMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class WordbookService {

    private static final String DEFAULT_COLOR = "#6d86ff";

    private final WordbookMapper wordbookMapper;
    private final WordMapper wordMapper;
    private final DictService dictService;

    public WordbookService(WordbookMapper wordbookMapper, WordMapper wordMapper, DictService dictService) {
        this.wordbookMapper = wordbookMapper;
        this.wordMapper = wordMapper;
        this.dictService = dictService;
    }

    public List<WordbookDto> findAll(Long userId) {
        List<Wordbook> books = wordbookMapper.selectList(new LambdaQueryWrapper<Wordbook>()
                .eq(Wordbook::getUserId, userId).orderByAsc(Wordbook::getId));
        LocalDate today = LocalDate.now();
        List<WordbookDto> out = new ArrayList<>();
        for (Wordbook b : books) {
            long total = wordMapper.selectCount(new LambdaQueryWrapper<Word>()
                    .eq(Word::getWordbookId, b.getId()));
            long due = wordMapper.selectCount(new LambdaQueryWrapper<Word>()
                    .eq(Word::getWordbookId, b.getId())
                    .eq(Word::getMastered, 0)
                    .le(Word::getDueDate, today));
            long learned = wordMapper.selectCount(new LambdaQueryWrapper<Word>()
                    .eq(Word::getWordbookId, b.getId())
                    .isNotNull(Word::getLastReviewedAt));
            long mastered = wordMapper.selectCount(new LambdaQueryWrapper<Word>()
                    .eq(Word::getWordbookId, b.getId())
                    .eq(Word::getMastered, 1));
            out.add(new WordbookDto(b, total, due, learned, mastered));
        }
        return out;
    }

    public WordbookDto create(Wordbook input, Long userId) {
        String name = input.getName() == null ? "" : input.getName().trim();
        if (name.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Wordbook name is required");
        }
        Wordbook book = new Wordbook();
        book.setUserId(userId);
        book.setName(name);
        book.setColor(input.getColor() == null || input.getColor().trim().isEmpty()
                ? DEFAULT_COLOR : input.getColor().trim());
        book.setDailyTarget(input.getDailyTarget() == null ? 0 : Math.max(0, Math.min(input.getDailyTarget(), 500)));
        book.setCreatedAt(LocalDateTime.now());
        wordbookMapper.insert(book);
        return new WordbookDto(book, 0, 0, 0, 0);
    }

    public WordbookDto update(Long id, Wordbook input, Long userId) {
        Wordbook existing = requireOwned(id, userId);
        if (input.getName() != null && !input.getName().trim().isEmpty()) {
            existing.setName(input.getName().trim());
        }
        if (input.getColor() != null && !input.getColor().trim().isEmpty()) {
            existing.setColor(input.getColor().trim());
        }
        if (input.getDailyTarget() != null) {
            existing.setDailyTarget(Math.max(0, Math.min(input.getDailyTarget(), 500)));
        }
        wordbookMapper.updateById(existing);
        long total = wordMapper.selectCount(new LambdaQueryWrapper<Word>().eq(Word::getWordbookId, id));
        long due = wordMapper.selectCount(new LambdaQueryWrapper<Word>()
                .eq(Word::getWordbookId, id).eq(Word::getMastered, 0).le(Word::getDueDate, LocalDate.now()));
        long learned = wordMapper.selectCount(new LambdaQueryWrapper<Word>()
                .eq(Word::getWordbookId, id).isNotNull(Word::getLastReviewedAt));
        long mastered = wordMapper.selectCount(new LambdaQueryWrapper<Word>()
                .eq(Word::getWordbookId, id).eq(Word::getMastered, 1));
        return new WordbookDto(existing, total, due, learned, mastered);
    }

    /** Create a wordbook pre-filled with words from the ECDICT dictionary for an exam tag. */
    public WordbookDto createPreset(String tag, String name, int limit, String color, Integer dailyTarget, Long userId) {
        List<DictEntry> entries = dictService.byTag(tag, limit);
        if (entries.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No words found — is the ECDICT dictionary imported? (tag " + tag + ")");
        }
        Wordbook book = new Wordbook();
        book.setUserId(userId);
        book.setName(name == null || name.trim().isEmpty() ? tag.toUpperCase() : name.trim());
        book.setColor(color == null || color.trim().isEmpty() ? DEFAULT_COLOR : color.trim());
        book.setDailyTarget(dailyTarget == null ? 0 : Math.max(0, Math.min(dailyTarget, 500)));
        book.setCreatedAt(LocalDateTime.now());
        wordbookMapper.insert(book);

        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();
        for (DictEntry e : entries) {
            Word w = new Word();
            w.setUserId(userId);
            w.setWordbookId(book.getId());
            w.setTerm(e.getWord());
            w.setPhonetic(e.getPhonetic());
            w.setMeaning(e.getTranslation() != null ? e.getTranslation() : e.getDefinition());
            w.setTags(tag.toLowerCase());
            w.setReps(0);
            w.setIntervalDays(0);
            w.setEase(WordService.DEFAULT_EASE);
            w.setWrong(0);
            w.setWrongCount(0);
            w.setMastered(0);
            w.setDueDate(today);
            w.setCreatedAt(now);
            wordMapper.insert(w);
        }
        return new WordbookDto(book, entries.size(), entries.size(), 0, 0);
    }

    public void delete(Long id, Long userId) {
        requireOwned(id, userId);
        // Remove the book's words too.
        wordMapper.delete(new LambdaQueryWrapper<Word>().eq(Word::getWordbookId, id));
        wordbookMapper.deleteById(id);
    }

    public Wordbook requireOwned(Long id, Long userId) {
        Wordbook book = wordbookMapper.selectById(id);
        if (book == null || book.getUserId() == null || !book.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Wordbook not found: " + id);
        }
        return book;
    }
}
