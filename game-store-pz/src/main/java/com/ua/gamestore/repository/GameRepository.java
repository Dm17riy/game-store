package com.ua.gamestore.repository;

import com.ua.gamestore.domain.Game;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface GameRepository {
    List<Game> findAll();

    List<Game> search(String query);

    Page<Game> findPage(String genre, String platform, Pageable pageable);

    List<Game> findByGenre(String genre);

    Optional<Game> findById(Long id);

    Game save(Game game);

    Optional<Game> replace(Game game);

    boolean deleteById(Long id);
}
