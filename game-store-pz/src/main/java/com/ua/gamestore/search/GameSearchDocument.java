package com.ua.gamestore.search;

import com.ua.gamestore.domain.Game;

public record GameSearchDocument(long id, String title, String studio, String description) {
    public static GameSearchDocument from(Game game) {
        return new GameSearchDocument(game.id(), game.title(), game.studio(), game.description());
    }
}
