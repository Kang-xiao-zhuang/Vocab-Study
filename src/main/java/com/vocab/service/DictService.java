package com.vocab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vocab.entity.DictEntry;
import com.vocab.mapper.DictMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/** Read-only access to the imported ECDICT dictionary (auto-fill + preset generation). */
@Service
public class DictService {

    private static final Logger log = LoggerFactory.getLogger(DictService.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** Exam tags supported for preset wordbooks. */
    public static final List<String> TAGS = Arrays.asList("zk", "gk", "cet4", "cet6", "ky", "toefl", "ielts", "gre");

    private final DictMapper dictMapper;

    public DictService(DictMapper dictMapper) {
        this.dictMapper = dictMapper;
    }

    /**
     * Fetch one bilingual example sentence for a word from Youdao's public JSON API
     * (server-side, so no browser CORS). ECDICT itself carries no example sentences.
     * Returns "English sentence\n中文翻译", or null if none / on any failure — callers must
     * treat null as "leave the word's example untouched".
     */
    public String fetchExample(String term) {
        if (term == null || term.trim().isEmpty()) return null;
        HttpURLConnection conn = null;
        try {
            String url = "https://dict.youdao.com/jsonapi?q=" + URLEncoder.encode(term.trim(), "UTF-8");
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(4000);
            conn.setReadTimeout(4000);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0");
            if (conn.getResponseCode() != 200) return null;
            StringBuilder sb = new StringBuilder();
            try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) sb.append(line);
            }
            JsonNode pairs = MAPPER.readTree(sb.toString())
                    .path("blng_sents_part").path("sentence-pair");
            if (pairs.isArray()) {
                for (JsonNode p : pairs) {
                    String en = strip(p.path("sentence").asText(""));
                    if (en.isEmpty()) en = strip(p.path("sentence-eng").asText(""));
                    String zh = strip(p.path("sentence-translation").asText(""));
                    if (!en.isEmpty()) {
                        String combined = zh.isEmpty() ? en : en + "\n" + zh;
                        return combined.length() > 480 ? combined.substring(0, 480) : combined;
                    }
                }
            }
        } catch (Exception e) {
            log.warn("fetchExample failed for '{}' — {}", term, e.getMessage());
        } finally {
            if (conn != null) conn.disconnect();
        }
        return null;
    }

    private String strip(String s) {
        return s == null ? "" : s.replaceAll("<[^>]+>", "").trim();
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
