package com.vocab.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

/** A user / account. Table is `app_user` because `user` is reserved in MySQL. */
@Data
@TableName("app_user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** Doubles as the login username. */
    private String name;

    /** BCrypt hash; never serialized to JSON. */
    @JsonIgnore
    private String password;

    /** Max new words to introduce per day. */
    @TableField("daily_new_limit")
    private Integer dailyNewLimit;

    /** Max review (already-seen) words per day. */
    @TableField("daily_review_limit")
    private Integer dailyReviewLimit;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
