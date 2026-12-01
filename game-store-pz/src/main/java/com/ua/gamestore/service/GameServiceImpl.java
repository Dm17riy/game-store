package com.ua.gamestore.service;

import com.ua.gamestore.domain.Game;
import com.ua.gamestore.exception.GameNotFoundException;
import com.ua.gamestore.repository.GameRepository;
import com.ua.gamestore.service.mapper.GameMapper;
import com.ua.gamestore.web.dto.GameCardDto;
import com.ua.gamestore.web.dto.GameDetailDto;
import com.ua.gamestore.web.dto.GameRequest;
import com.ua.gamestore.web.dto.PageDto;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

@Service
public class GameServiceImpl implements GameService {
    private static final Set<String> SORT_FIELDS = Set.of("id", "title", "price", "releaseYear");

    private final GameRepository repository;
    private final GameMapper mapper;

    public GameServiceImpl(GameRepository repository, GameMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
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
        return mapper.toDetail(repository.save(mapper.toDomain(request)));
    }

    @Override
    public GameDetailDto update(Long id, GameRequest request) {
        Game replacement = mapper.toDomain(request);
        replacement.setId(id);
        Game game = repository.replace(replacement)
                .orElseThrow(() -> new GameNotFoundException(id));
        return mapper.toDetail(game);
    }

    @Override
    public void delete(Long id) {
        if (!repository.deleteById(id)) {
            throw new GameNotFoundException(id);
        }
    }
}
