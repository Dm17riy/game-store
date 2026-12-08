package com.ua.gamestore.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

@Document("reviews")
public record Review(@Id String id, Long gameId, String author, int rating, String text, Instant createdAt,
                     List<Reply> replies) {
    public Review {
        replies = replies == null ? List.of() : List.copyOf(replies);
    }

    public record Reply(String author, String text, Instant createdAt) {
    }
}
