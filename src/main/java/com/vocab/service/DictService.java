package com.vocab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vocab.entity.DictEntry;
import com.vocab.mapper.DictMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;

/** Read-only access to the imported ECDICT dictionary (auto-fill + preset generation). */
@Service
public class DictService {

    /** Exam tags supported for preset wordbooks. */
    public static final List<String> TAGS = Arrays.asList("zk", "gk", "cet4", "cet6", "ky", "toefl", "ielts", "gre");

    private final DictMapper dictMapper;

    public DictService(DictMapper dictMapper) {
        this.dictMapper = dictMapper;
    }

    /** Look up a single word (case-insensitive via the table collation). Returns null if not found. */
    public DictEntry lookup(String term) {
        if (term == null || term.trim().isEmpty()) return null;
        return dictMapper.selectOne(new LambdaQueryWrapper<DictEntry>()
                .eq(DictEntry::getWord, term.trim())
                .last("LIMIT 1"));
    }

    /** Words carrying the given exam tag, most-frequent first, capped at `limit`. */
    public List<DictEntry> byTag(String tag, int limit) {
        String t = tag == null ? "" : tag.trim().toLowerCase();
        if (!TAGS.contains(t)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown tag: " + tag);
        }
        int n = Math.max(1, Math.min(limit, 5000));
        // Non-zero frequencies first (ascending), so the most common words come first.
        return dictMapper.selectList(new LambdaQueryWrapper<DictEntry>()
                .like(DictEntry::getTag, t)
                .last("ORDER BY (frq = 0), frq ASC LIMIT " + n));
    }
}
