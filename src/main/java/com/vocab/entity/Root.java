package com.vocab.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** A word root/stem shared by a family of words, e.g. code "spec·spect", meaning "看 / to look". */
@Data
@TableName("root")
public class Root {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Display form, e.g. "spec·spect". */
    private String code;

    /** Meaning, e.g. "看 / to look". */
    private String meaning;

    /** Etymology note, e.g. "拉丁 specere(看)". */
    private String origin;
}
