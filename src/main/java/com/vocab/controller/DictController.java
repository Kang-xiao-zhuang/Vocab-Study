package com.vocab.controller;

import com.vocab.entity.DictEntry;
import com.vocab.service.DictService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dict")
public class DictController {

    private final DictService service;

    public DictController(DictService service) {
        this.service = service;
    }

    /** Auto-fill lookup. Returns the dictionary entry, or an empty body if not found. */
    @GetMapping("/lookup")
    public DictEntry lookup(@RequestParam String term) {
        return service.lookup(term);
    }

    /** One bilingual example sentence (fetched from Youdao). `{ example: null }` if none. */
    @GetMapping("/example")
    public java.util.Map<String, String> example(@RequestParam String term) {
        return java.util.Collections.singletonMap("example", service.fetchExample(term));
    }
}
