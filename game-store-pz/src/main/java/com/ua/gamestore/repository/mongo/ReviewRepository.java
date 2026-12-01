package com.ua.gamestore.repository.mongo;

import com.ua.gamestore.domain.Review;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends MongoRepository<Review, String> {
    List<Review> findByGameIdOrderByCreatedAtDescIdDesc(Long gameId);

    Optional<Review> findByIdAndGameId(String id, Long gameId);

    long deleteByIdAndGameId(String id, Long gameId);
}
