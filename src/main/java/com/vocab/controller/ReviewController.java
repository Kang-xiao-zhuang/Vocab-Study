package com.vocab.controller;

import com.vocab.dto.QuizQuestion;
import com.vocab.entity.Word;
import com.vocab.security.SecurityUtil;
import com.vocab.service.ReviewService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/review")
public class ReviewController {

    private final ReviewService service;

    public ReviewController(ReviewService service) {
        this.service = service;
    }

    /** Words due for review today (optionally within one wordbook). */
    @GetMapping("/due")
    public List<Word> due(@RequestParam(required = false) Long wordbookId,
                          @RequestParam(required = false) Integer limit) {
        return service.due(SecurityUtil.currentUserId(), wordbookId, limit);
    }

    /** Multiple-choice questions for a study session. wrong=true quizzes the mistakes book. */
    @GetMapping("/quiz")
    public List<QuizQuestion> quiz(@RequestParam(required = false) Long wordbookId,
                                   @RequestParam(required = false, defaultValue = "false") boolean wrong,
                                   @RequestParam(required = false, defaultValue = "false") boolean extra,
                                   @RequestParam(required = false) Integer limit) {
        return service.quiz(SecurityUtil.currentUserId(), wordbookId, wrong, extra, limit);
    }

    /** Grade a review: grade = again | hard | good | easy. */
    @PostMapping("/{id}")
    public Word review(@PathVariable Long id, @RequestParam String grade) {
        return service.review(id, grade, SecurityUtil.currentUserId());
    }

    /** Mark a word as mastered — it graduates off the curve and is no longer quizzed. */
    @PostMapping("/{id}/master")
    public Word master(@PathVariable Long id) {
        return service.setMastered(id, true, SecurityUtil.currentUserId());
    }

    /** Restore a mastered word back to the review curve (resets its SRS state). */
    @DeleteMapping("/{id}/master")
    public Word unmaster(@PathVariable Long id) {
        return service.setMastered(id, false, SecurityUtil.currentUserId());
    }
}
