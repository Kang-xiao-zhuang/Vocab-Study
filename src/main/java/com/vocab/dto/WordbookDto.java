package com.vocab.dto;

import com.vocab.entity.Wordbook;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** A wordbook plus its word count and how many are due for review today. */
@Data
@NoArgsConstructor
public class WordbookDto {

    private Long id;
    private Long userId;
    private String name;
    private String color;
    private Integer dailyTarget;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    /** Total words in this book. */
    private long total;

    /** Words due for review today (dueDate <= today). */
    private long due;

    /** Words already studied at least once (for the plan's remaining estimate). */
    private long learned;

    /** Words that have graduated off the curve (mastered). */
    private long mastered;

    public WordbookDto(Wordbook w, long total, long due, long learned, long mastered) {
        this.id = w.getId();
        this.userId = w.getUserId();
        this.name = w.getName();
        this.color = w.getColor();
        this.dailyTarget = w.getDailyTarget();
        this.createdAt = w.getCreatedAt();
        this.total = total;
        this.due = due;
        this.learned = learned;
        this.mastered = mastered;
    }
}
