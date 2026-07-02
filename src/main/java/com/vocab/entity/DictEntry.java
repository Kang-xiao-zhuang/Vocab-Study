package com.vocab.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * A read-only entry from the imported ECDICT offline dictionary (table `dict`).
 * Only the columns we use are mapped; the ECDICT CSV has more (collins, oxford, bnc, exchange, detail, audio).
 */
@Data
@TableName("dict")
public class DictEntry {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Headword. */
    private String word;

    /** Phonetic, e.g. "'wɜːd". */
    private String phonetic;

    /** English definition. */
    private String definition;

    /** Chinese translation (with part-of-speech prefixes, newline-separated). */
    private String translation;

    /** Part-of-speech ratios, e.g. "n:80/v:20". */
    private String pos;

    /** Exam tags, space-separated: zk gk cet4 cet6 ky toefl ielts gre. */
    private String tag;

    /** Frequency rank (smaller = more common; 0 = unknown). */
    private Integer frq;

    /** Word forms, e.g. "p:studied/d:studied/i:studying/3:studies" (past/pp/ing/3rd/plural/...). */
    private String exchange;
}
