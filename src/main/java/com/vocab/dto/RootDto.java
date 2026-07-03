package com.vocab.dto;

import com.vocab.entity.Root;
import lombok.Data;
import lombok.NoArgsConstructor;

/** A root plus how many words are in its family (for the list). */
@Data
@NoArgsConstructor
public class RootDto {
    private Long id;
    private String code;
    private String meaning;
    private long wordCount;

    public RootDto(Root r, long wordCount) {
        this.id = r.getId();
        this.code = r.getCode();
        this.meaning = r.getMeaning();
        this.wordCount = wordCount;
    }
}
