package com.ua.gamestore.search;

import com.ua.gamestore.domain.Game;

import java.util.List;

public interface GameSearchIndex {
    void initialize();
    void index(Game game);
    void delete(long id);
    List<Long> search(String query);
}
