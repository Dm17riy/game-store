package com.ua.gamestore.service;

import com.ua.gamestore.repository.jpa.GameJpaRepository;
import com.ua.gamestore.service.mapper.GameMapper;
import com.ua.gamestore.web.dto.GameCardDto;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Profile("!inmemory")
public class GameCatalogQueries {
    private final GameJpaRepository games;
    private final GameMapper mapper;

    public GameCatalogQueries(GameJpaRepository games, GameMapper mapper) {
        this.games = games;
        this.mapper = mapper;
    }

    public List<GameCardDto> affordable() {
        return games.findAffordable().stream().map(mapper::toCard).toList();
    }

    public long countByGenre(String genre) {
        return games.countByGenreFunction(genre.strip());
    }
}
