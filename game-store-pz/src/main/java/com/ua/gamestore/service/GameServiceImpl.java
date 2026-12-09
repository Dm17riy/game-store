package com.ua.gamestore.service;

import com.ua.gamestore.domain.Game;
import com.ua.gamestore.exception.GameNotFoundException;
import com.ua.gamestore.repository.GameRepository;
import com.ua.gamestore.search.GameSearchIndex;
import com.ua.gamestore.service.mapper.GameMapper;
import com.ua.gamestore.web.dto.GameCardDto;
import com.ua.gamestore.web.dto.GameDetailDto;
import com.ua.gamestore.web.dto.GameRequest;
import com.ua.gamestore.web.dto.PageDto;
import org.opensearch.client.opensearch._types.OpenSearchException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.UncheckedIOException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

@Service
public class GameServiceImpl implements GameService {
    private static final Set<String> SORT_FIELDS = Set.of("id", "title", "price", "releaseYear");

    private final GameRepository repository;
    private static final Logger log = LoggerFactory.getLogger(GameServiceImpl.class);

    private final GameMapper mapper;
    private final Optional<GameSearchIndex> searchIndex;

    public GameServiceImpl(GameRepository repository, GameMapper mapper, Optional<GameSearchIndex> searchIndex) {
        this.repository = repository;
        this.mapper = mapper;
        this.searchIndex = searchIndex;
    }

    @Override
    public List<GameCardDto> findAll() {
        return findAll(null);
    }

    @Override
    public List<GameCardDto> findAll(String genre) {
        return findAll(genre, null);
    }

    @Override
    public List<GameCardDto> findAll(String genre, String platform) {
        List<Game> games = (genre == null || genre.isBlank())
                ? repository.findAll()
                : repository.findByGenre(genre.strip());
        String selectedPlatform = platform == null ? "" : platform.strip();
        return games.stream()
                .filter(game -> selectedPlatform.isEmpty() || selectedPlatform.equalsIgnoreCase(game.platform()))
                .map(mapper::toCard)
                .toList();
    }

    @Override
    public PageDto<GameCardDto> findPage(String genre, String platform, Pageable pageable) {
        Sort sort = pageable.getSort();
        for (Sort.Order order : sort) {
            if (!SORT_FIELDS.contains(order.getProperty())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported sort field: " + order.getProperty());
            }
        }
        if (sort.getOrderFor("id") == null) {
            sort = sort.and(Sort.by("id"));
        }
        Pageable stablePage = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
        return PageDto.from(repository.findPage(filter(genre), filter(platform), stablePage).map(mapper::toCard));
    }

    @Override
    public List<GameCardDto> search(String query) {
        if (query.isBlank()) {
            return List.of();
        }
        return repository.search(query.strip()).stream().map(mapper::toCard).toList();
    }

    @Override
    public List<GameCardDto> searchExternal(String query) {
        GameSearchIndex index = searchIndex.orElseThrow(() ->
                new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "OpenSearch is disabled"));
        if (query.isBlank()) {
            return List.of();
        }
        try {
            return index.search(query.strip()).stream()
                    .map(repository::findById).flatMap(Optional::stream)
                    .map(mapper::toCard).toList();
        } catch (UncheckedIOException | OpenSearchException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "OpenSearch is unavailable", e);
        }
    }

    private static String filter(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    @Override
    public GameDetailDto findById(Long id) {
        Game game = repository.findById(id).orElseThrow(() -> new GameNotFoundException(id));
        return mapper.toDetail(game);
    }

    @Override
    public GameDetailDto create(GameRequest request) {
        Game game = repository.save(mapper.toDomain(request));
        syncIndex(game.id(), index -> index.index(game));
        return mapper.toDetail(game);
    }

    @Override
    public GameDetailDto update(Long id, GameRequest request) {
        Game replacement = mapper.toDomain(request);
        replacement.setId(id);
        Game game = repository.replace(replacement)
                .orElseThrow(() -> new GameNotFoundException(id));
        syncIndex(id, index -> index.index(game));
        return mapper.toDetail(game);
    }

    @Override
    public void delete(Long id) {
        if (!repository.deleteById(id)) {
            throw new GameNotFoundException(id);
        }
        syncIndex(id, index -> index.delete(id));
    }

    private void syncIndex(long id, Consumer<GameSearchIndex> operation) {
        searchIndex.ifPresent(index -> {
            try {
                operation.accept(index);
            } catch (UncheckedIOException | OpenSearchException e) {
                log.warn("Catalog change was saved, but OpenSearch sync failed for game {}", id, e);
            }
        });
    }
}
