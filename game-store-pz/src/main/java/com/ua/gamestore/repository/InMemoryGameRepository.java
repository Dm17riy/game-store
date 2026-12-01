package com.ua.gamestore.repository;

import com.ua.gamestore.domain.Game;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
@Profile("inmemory")
public class InMemoryGameRepository implements GameRepository {
    private final Map<Long, Game> games = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    @Override
    public List<Game> search(String query) {
        List<String> terms = words(query);
        if (terms.isEmpty()) {
            return List.of();
        }
        return findAll().stream()
                .filter(game -> words(game.title() + " " + (game.description() == null ? "" : game.description()))
                        .containsAll(terms))
                .toList();
    }

    private static List<String> words(String text) {
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+"))
                .filter(word -> !word.isEmpty())
                .toList();
    }

    @Override
    public List<Game> findAll() {
        return games.values().stream().sorted(Comparator.comparing(Game::id)).toList();
    }

    @Override
    public Page<Game> findPage(String genre, String platform, Pageable pageable) {
        Comparator<Game> comparator = (first, second) -> 0;
        for (Sort.Order order : pageable.getSort()) {
            Comparator<Game> byField = switch (order.getProperty()) {
                case "title" -> Comparator.comparing(Game::title);
                case "price" -> Comparator.comparing(Game::price);
                case "releaseYear" -> Comparator.comparingInt(Game::releaseYear);
                default -> Comparator.comparing(Game::id);
            };
            comparator = comparator.thenComparing(order.isAscending() ? byField : byField.reversed());
        }
        List<Game> matches = games.values().stream()
                .filter(game -> genre == null || genre.equalsIgnoreCase(game.genre()))
                .filter(game -> platform == null || platform.equalsIgnoreCase(game.platform()))
                .sorted(comparator)
                .toList();
        int start = (int) Math.min(pageable.getOffset(), matches.size());
        int end = start + Math.min(pageable.getPageSize(), matches.size() - start);
        return new PageImpl<>(matches.subList(start, end), pageable, matches.size());
    }

    @Override
    public List<Game> findByGenre(String genre) {
        return findAll().stream()
                .filter(game -> genre.equalsIgnoreCase(game.genre()))
                .toList();
    }

    @Override
    public Optional<Game> findById(Long id) {
        return Optional.ofNullable(games.get(id));
    }

    @Override
    public Game save(Game game) {
        if (game.id() == null) {
            Long id = sequence.incrementAndGet();
            game = new Game(id, game.title(), game.studio(), game.genre(),
                    game.price(), game.releaseYear(), game.description(), game.platform());
        } else {
            sequence.accumulateAndGet(game.id(), Math::max);
        }
        games.put(game.id(), game);
        return game;
    }

    @Override
    public Optional<Game> replace(Game game) {
        return games.replace(game.id(), game) == null ? Optional.empty() : Optional.of(game);
    }

    @Override
    public boolean deleteById(Long id) {
        return games.remove(id) != null;
    }
}
