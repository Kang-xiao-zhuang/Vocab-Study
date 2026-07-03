package com.vocab.dto;

import com.vocab.entity.Word;
import lombok.Data;

import java.util.List;

/** Add many words to a wordbook at once (e.g. a whole root family). */
@Data
public class BatchWordsRequest {
    private Long wordbookId;
    private List<Word> words;
}
