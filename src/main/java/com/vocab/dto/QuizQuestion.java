package com.vocab.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/** One multiple-choice question: show the word, pick the correct meaning from `options`. */
@Data
@AllArgsConstructor
public class QuizQuestion {
    private Long id;
    private String term;
    private String phonetic;
    private String meaning;          // the correct meaning
    private List<String> options;    // meaning choices (recognize mode) — includes `meaning`
    private List<String> termOptions; // term choices (reverse mode) — includes `term`
    private String example;          // example sentence, for the new-word learn card
    private boolean fresh;           // true = word's first-ever review → show the learn card first
}
