package com.ua.gamestore.repository.jpa;

import com.ua.gamestore.domain.Game;
import com.ua.gamestore.repository.GameRepository;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
@Primary
@Profile("!inmemory")
public class JpaGameRepositoryAdapter implements GameRepository {
    private static final Sort BY_ID = Sort.by("id");

    private final GameJpaRepository jpa;

    @Override
    public List<Game> search(String query) {
        return jpa.searchFullText(query);
    }

    public JpaGameRepositoryAdapter(GameJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<Game> findAll() {
        return jpa.findAll(BY_ID);
    }

    @Override
    public Page<Game> findPage(String genre, String platform, Pageable pageable) {
        return jpa.findPage(genre == null ? "" : genre, platform == null ? "" : platform, pageable);
    }

    @Override
    public List<Game> findByGenre(String genre) {
        return jpa.findByGenreIgnoreCase(genre, BY_ID);
    }

    @Override
    public Optional<Game> findById(Long id) {
        return jpa.findById(id);
    }

    @Override
    public Game save(Game game) {
        return jpa.save(game);
    }

    @Override
    @Transactional
    public Optional<Game> replace(Game replacement) {
        return jpa.findForUpdate(replacement.id()).map(game -> {
            game.setTitle(replacement.title());
            game.setStudio(replacement.studio());
            game.setGenre(replacement.genre());
            game.setPrice(replacement.price());
            game.setReleaseYear(replacement.releaseYear());
            game.setDescription(replacement.description());
            game.setPlatform(replacement.platform());
            return game;
        });
    }

    @Override
    @Transactional
    public boolean deleteById(Long id) {
        return jpa.deleteGame(id) > 0;
    }
}
