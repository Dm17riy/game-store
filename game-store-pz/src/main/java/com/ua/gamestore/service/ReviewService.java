package com.ua.gamestore.service;

import com.ua.gamestore.domain.Review;
import com.ua.gamestore.exception.GameNotFoundException;
import com.ua.gamestore.exception.ReviewNotFoundException;
import com.ua.gamestore.repository.GameRepository;
import com.ua.gamestore.repository.mongo.ReviewRepository;
import com.ua.gamestore.web.dto.ReplyRequest;
import com.ua.gamestore.web.dto.ReviewDto;
import com.ua.gamestore.web.dto.ReviewRequest;
import org.springframework.context.annotation.Profile;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Profile("!inmemory")
public class ReviewService {
    private final GameRepository games;
    private final ReviewRepository reviews;
    private final MongoOperations mongo;

    public ReviewService(GameRepository games, ReviewRepository reviews, MongoOperations mongo) {
        this.games = games;
        this.reviews = reviews;
        this.mongo = mongo;
    }

    public List<ReviewDto> findAll(Long gameId, String replyAuthor) {
        requireGame(gameId);
        List<Review> matches = replyAuthor == null || replyAuthor.isBlank()
                ? reviews.findByGameIdOrderByCreatedAtDescIdDesc(gameId)
                : reviews.findByGameIdAndReplies_AuthorIgnoreCaseOrderByCreatedAtDescIdDesc(gameId, replyAuthor.strip());
        return matches.stream().map(ReviewDto::from).toList();
    }

    public ReviewDto findById(Long gameId, String reviewId) {
        requireGame(gameId);
        return reviews.findByIdAndGameId(reviewId, gameId)
                .map(ReviewDto::from)
                .orElseThrow(() -> new ReviewNotFoundException(reviewId));
    }

    public ReviewDto create(Long gameId, ReviewRequest request) {
        requireGame(gameId);
        Review review = new Review(UUID.randomUUID().toString(), gameId, request.author().strip(), request.rating(),
                request.text().strip(), Instant.now(), List.of());
        return ReviewDto.from(reviews.insert(review));
    }

    public ReviewDto update(Long gameId, String reviewId, ReviewRequest request) {
        requireGame(gameId);
        Update changes = new Update().set("author", request.author().strip())
                .set("rating", request.rating()).set("text", request.text().strip());
        return modify(gameId, reviewId, changes);
    }

    public ReviewDto addReply(Long gameId, String reviewId, ReplyRequest request) {
        requireGame(gameId);
        var reply = new Review.Reply(request.author().strip(), request.text().strip(), Instant.now());
        return modify(gameId, reviewId, new Update().push("replies", reply));
    }

    private ReviewDto modify(Long gameId, String reviewId, Update changes) {
        Query query = Query.query(Criteria.where("id").is(reviewId).and("gameId").is(gameId));
        Review review = mongo.findAndModify(query, changes, FindAndModifyOptions.options().returnNew(true), Review.class);
        return Optional.ofNullable(review).map(ReviewDto::from)
                .orElseThrow(() -> new ReviewNotFoundException(reviewId));
    }

    public void delete(Long gameId, String reviewId) {
        requireGame(gameId);
        if (reviews.deleteByIdAndGameId(reviewId, gameId) == 0) {
            throw new ReviewNotFoundException(reviewId);
        }
    }

    private void requireGame(Long gameId) {
        games.findById(gameId).orElseThrow(() -> new GameNotFoundException(gameId));
    }
}
