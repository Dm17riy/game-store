package com.ua.gamestore.service;

import com.ua.gamestore.web.dto.GameCardDto;
import com.ua.gamestore.web.dto.GameDetailDto;
import com.ua.gamestore.web.dto.GameRequest;

import com.ua.gamestore.web.dto.PageDto;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface GameService {
    List<GameCardDto> findAll();

    List<GameCardDto> search(String query);

    List<GameCardDto> searchExternal(String query);

    PageDto<GameCardDto> findPage(String genre, String platform, Pageable pageable);

    List<GameCardDto> findAll(String genre);

    List<GameCardDto> findAll(String genre, String platform);

    GameDetailDto findById(Long id);

    GameDetailDto create(GameRequest request);

    GameDetailDto update(Long id, GameRequest request);

    void delete(Long id);
}
