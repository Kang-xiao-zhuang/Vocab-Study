package com.vocab.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * A single vocabulary entry plus its spaced-repetition (SM-2) scheduling state.
 * `term` is the headword; `text`/`word` are avoided as column names on purpose.
 */
@Data
@TableName("word")
public class Word {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long wordbookId;

    /** The headword being learned. */
    private String term;

    /** Phonetic / pronunciation, e.g. "/ˈwɜːrd/". */
    private String phonetic;

    /** Definition / translation. */
    private String meaning;

    /** Example sentence. */
    private String example;

    /** Free-form tags, comma-separated (e.g. "n.,exam"). */
    private String tags;

    // ===== SM-2 spaced-repetition state =====

    /** Consecutive successful reviews. */
    private Integer reps;

    /** Current interval in days until the next review. */
    @TableField("interval_days")
    private Integer intervalDays;

    /** SM-2 ease factor (>= 1.3), default 2.5. */
    private Double ease;

    /** 1 if currently in the mistakes book (last quiz answer was wrong), else 0. */
    private Integer wrong;

    /** Total number of times answered incorrectly. */
    @TableField("wrong_count")
    private Integer wrongCount;

    /** 1 if the word has graduated (mastered) and should no longer be quizzed, else 0. */
    private Integer mastered;

    /** Date this word is next due for review. */
    @TableField("due_date")
    private LocalDate dueDate;

    @TableField("last_reviewed_at")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastReviewedAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
