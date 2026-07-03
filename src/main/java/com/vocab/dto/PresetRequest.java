package com.vocab.dto;

import lombok.Data;

/** Request to generate a preset wordbook from the ECDICT dictionary. */
@Data
public class PresetRequest {
    private String tag;         // zk | gk | cet4 | cet6 | ky | toefl | ielts | gre
    private String name;        // optional display name (defaults to the tag)
    private Integer limit;      // how many words (most-frequent first)
    private String color;       // optional accent color
    private Integer dailyTarget; // study plan: new words per day (0 = none)
}
