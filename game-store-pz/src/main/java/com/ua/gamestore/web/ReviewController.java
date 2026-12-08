package com.ua.gamestore.web;

import com.ua.gamestore.service.ReviewService;
import com.ua.gamestore.web.dto.ReplyRequest;
import com.ua.gamestore.web.dto.ReviewDto;
import com.ua.gamestore.web.dto.ReviewRequest;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@Profile("!inmemory")
@RequestMapping("/api/games/{gameId}/reviews")
public class ReviewController {
    private final ReviewService reviews;

    public ReviewController(ReviewService reviews) {
        this.reviews = reviews;
    }

    @GetMapping
    public List<ReviewDto> findAll(@PathVariable("gameId") Long gameId,
                                      @RequestParam(name = "replyAuthor", required = false) String replyAuthor) {
        return reviews.findAll(gameId, replyAuthor);
    }

    @GetMapping("/{reviewId}")
    public ReviewDto findById(@PathVariable("gameId") Long gameId, @PathVariable("reviewId") String reviewId) {
        return reviews.findById(gameId, reviewId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewDto create(@PathVariable("gameId") Long gameId, @Valid @RequestBody ReviewRequest request) {
        return reviews.create(gameId, request);
    }

    @PutMapping("/{reviewId}")
    public ReviewDto update(@PathVariable("gameId") Long gameId, @PathVariable("reviewId") String reviewId,
                            @Valid @RequestBody ReviewRequest request) {
        return reviews.update(gameId, reviewId, request);
    }

    @PostMapping("/{reviewId}/replies")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewDto addReply(@PathVariable("gameId") Long gameId, @PathVariable("reviewId") String reviewId,
                              @Valid @RequestBody ReplyRequest request) {
        return reviews.addReply(gameId, reviewId, request);
    }

    @DeleteMapping("/{reviewId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("gameId") Long gameId, @PathVariable("reviewId") String reviewId) {
        reviews.delete(gameId, reviewId);
    }
}
