package com.vocab.dto;

import lombok.Data;

/** Per-user study settings (daily caps). */
@Data
public class SettingsDto {
    private Integer dailyNewLimit;
    private Integer dailyReviewLimit;
}
