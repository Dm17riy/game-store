package com.ua.gamestore.web.dto;

import com.ua.gamestore.domain.Review;

import java.time.Instant;

public record ReviewDto(String id, Long gameId, String author, int rating, String text, Instant createdAt) {
    public static ReviewDto from(Review review) {
        return new ReviewDto(review.id(), review.gameId(), review.author(), review.rating(),
                review.text(), review.createdAt());
    }
}
