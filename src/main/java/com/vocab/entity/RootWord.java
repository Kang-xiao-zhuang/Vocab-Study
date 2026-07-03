package com.vocab.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** One member of a root's word family, with its affix breakdown. */
@Data
@TableName("root_word")
public class RootWord {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("root_id")
    private Long rootId;

    /** The word, e.g. "inspect". */
    private String term;

    /** Phonetic, e.g. "/'ænɪml/" (from engra). */
    private String phonetic;

    /** Affix derivation / mnemonic, e.g. "in-(向内)+spect(看)→往里看". */
    private String breakdown;

    /** Chinese meaning, e.g. "检查". */
    private String meaning;
}
