package com.vocab.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;

/** One row per user per day: how much was studied (for streaks, stats, daily limits). */
@Data
@TableName("review_log")
public class ReviewLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    @TableField("log_date")
    private LocalDate logDate;

    /** Total answers graded that day. */
    private Integer reviewed;

    /** Correct answers that day. */
    private Integer correct;

    /** New words introduced that day (first-ever review). */
    @TableField("new_count")
    private Integer newCount;
}
