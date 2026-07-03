package com.vocab.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** A prefix or suffix, e.g. "un-" (prefix) = 不/否定. */
@Data
@TableName("affix")
public class Affix {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Display form, e.g. "un-" or "-able". */
    private String code;

    /** "prefix" or "suffix". */
    private String kind;

    /** Meaning, e.g. "不 / 否定". */
    private String meaning;

    /** Example words, "word 释义" pairs separated by ";" e.g. "unhappy 不开心;undo 撤销". */
    private String examples;
}
