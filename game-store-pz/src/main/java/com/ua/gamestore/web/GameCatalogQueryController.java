package com.ua.gamestore.web;

import com.ua.gamestore.service.GameCatalogQueries;
import com.ua.gamestore.web.dto.GameCardDto;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@Profile("!inmemory")
@RequestMapping("/api/games")
public class GameCatalogQueryController {
    private final GameCatalogQueries queries;

    public GameCatalogQueryController(GameCatalogQueries queries) {
        this.queries = queries;
    }

    @GetMapping("/affordable")
    public List<GameCardDto> affordable() {
        return queries.affordable();
    }

    @GetMapping("/count-by-genre")
    public GenreCount countByGenre(@RequestParam("genre") String genre) {
        return new GenreCount(genre.strip(), queries.countByGenre(genre));
    }

    public record GenreCount(String genre, long count) {
    }
}
