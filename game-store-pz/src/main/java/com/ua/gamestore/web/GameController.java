package com.ua.gamestore.web;

import com.ua.gamestore.service.GameService;
import com.ua.gamestore.web.dto.GameCardDto;
import com.ua.gamestore.web.dto.GameDetailDto;
import com.ua.gamestore.web.dto.GameRequest;
import com.ua.gamestore.web.dto.PageDto;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/games")
public class GameController {
    private final GameService service;

    public GameController(GameService service) {
        this.service = service;
    }

    @GetMapping
    public List<GameCardDto> findAll(@RequestParam(name = "genre", required = false) String genre,
                                     @RequestParam(name = "platform", required = false) String platform) {
        return platform == null ? service.findAll(genre) : service.findAll(genre, platform);
    }

    @GetMapping("/page")
    public PageDto<GameCardDto> page(@RequestParam(name = "genre", required = false) String genre,
                                     @RequestParam(name = "platform", required = false) String platform,
                                     Pageable pageable) {
        return service.findPage(genre, platform, pageable);
    }

    @GetMapping("/search")
    public List<GameCardDto> search(@RequestParam("q") String query,
                                   @RequestParam(name = "mode", defaultValue = "postgres") String mode) {
        return switch (mode) {
            case "postgres" -> service.search(query);
            case "opensearch" -> service.searchExternal(query);
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Unsupported search mode");
        };
    }

    @GetMapping("/{id}")
    public GameDetailDto findById(@PathVariable("id") Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GameDetailDto create(@Valid @RequestBody GameRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public GameDetailDto update(@PathVariable("id") Long id, @Valid @RequestBody GameRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id) {
        service.delete(id);
    }
}
