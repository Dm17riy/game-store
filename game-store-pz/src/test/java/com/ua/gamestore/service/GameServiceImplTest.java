package com.ua.gamestore.service;

import com.ua.gamestore.domain.Game;
import com.ua.gamestore.exception.GameNotFoundException;
import com.ua.gamestore.repository.GameRepository;
import com.ua.gamestore.service.mapper.GameMapper;
import com.ua.gamestore.web.dto.GameCardDto;
import com.ua.gamestore.web.dto.GameDetailDto;
import com.ua.gamestore.web.dto.GameRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GameServiceImplTest {
    private final GameRepository repository = mock(GameRepository.class);
    private final GameMapper mapper = mock(GameMapper.class);
    private final GameService service = new GameServiceImpl(repository, mapper, Optional.empty());
    private final GameRequest request = new GameRequest("Hades", "Supergiant Games",
            "Roguelite", new BigDecimal("499.00"), 2020, "Escape the Underworld.", "PC");

    @Test
    void findAllReturnsCards() {
        Game game = game(1L, "PC");
        GameCardDto card = new GameCardDto(1L, request.title(), request.genre(), request.price());
        when(repository.findAll()).thenReturn(List.of(game));
        when(mapper.toCard(game)).thenReturn(card);

        assertThat(service.findAll()).containsExactly(card);
    }

    @Test
    void findAllCombinesGenreAndPlatformFilters() {
        Game pcGame = game(1L, "PC");
        Game switchGame = game(2L, "Nintendo Switch");
        GameCardDto card = new GameCardDto(1L, request.title(), request.genre(), request.price());
        when(repository.findByGenre("Roguelite")).thenReturn(List.of(pcGame, switchGame));
        when(mapper.toCard(pcGame)).thenReturn(card);

        assertThat(service.findAll(" Roguelite ", " pc ")).containsExactly(card);
    }

    @Test
    void findByIdReturnsGameDetails() {
        Game game = game(1L, "PC");
        GameDetailDto details = details(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(game));
        when(mapper.toDetail(game)).thenReturn(details);

        assertThat(service.findById(1L)).isEqualTo(details);
    }

    @Test
    void findByIdThrowsWhenGameIsMissing() {
        when(repository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(999L)).isInstanceOf(GameNotFoundException.class);
        verifyNoInteractions(mapper);
    }

    @Test
    void createReturnsTheIdAssignedByRepository() {
        Game draft = game(null, "PC");
        Game saved = game(2L, "PC");
        GameDetailDto details = details(2L);
        when(mapper.toDomain(request)).thenReturn(draft);
        when(repository.save(draft)).thenReturn(saved);
        when(mapper.toDetail(saved)).thenReturn(details);

        assertThat(service.create(request)).isEqualTo(details);
        verify(repository).save(argThat(game -> game.id() == null));
    }

    @Test
    void updateUsesTheIdFromThePath() {
        Game replacement = game(null, "PC");
        GameDetailDto details = details(1L);
        when(mapper.toDomain(request)).thenReturn(replacement);
        when(repository.replace(replacement)).thenReturn(Optional.of(replacement));
        when(mapper.toDetail(replacement)).thenReturn(details);

        assertThat(service.update(1L, request)).isEqualTo(details);
        verify(repository).replace(argThat(game -> Long.valueOf(1L).equals(game.id())));
    }

    @Test
    void updateThrowsWhenGameIsMissing() {
        Game replacement = game(null, "PC");
        when(mapper.toDomain(request)).thenReturn(replacement);
        when(repository.replace(replacement)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(999L, request)).isInstanceOf(GameNotFoundException.class);
    }

    @Test
    void deleteRemovesGameById() {
        when(repository.deleteById(1L)).thenReturn(true);

        service.delete(1L);

        verify(repository).deleteById(1L);
    }

    @Test
    void deleteThrowsWhenGameIsMissing() {
        when(repository.deleteById(999L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(999L)).isInstanceOf(GameNotFoundException.class);
    }

    private Game game(Long id, String platform) {
        return new Game(id, request.title(), request.studio(), request.genre(),
                request.price(), request.releaseYear(), request.description(), platform);
    }

    private GameDetailDto details(Long id) {
        return new GameDetailDto(id, request.title(), request.studio(), request.genre(),
                request.price(), request.releaseYear(), request.description(), request.platform());
    }
}
