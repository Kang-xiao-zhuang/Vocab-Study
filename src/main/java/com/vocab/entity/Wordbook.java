package com.vocab.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/** A deck / word list that groups words (e.g. "GRE", "考研", "日常"). */
@Data
@TableName("wordbook")
public class Wordbook {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String name;

    /** Hex accent color for the UI, e.g. "#6d86ff". */
    private String color;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
