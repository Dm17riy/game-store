package com.ua.gamestore.web;

import com.ua.gamestore.exception.GameNotFoundException;
import com.ua.gamestore.service.GameService;
import com.ua.gamestore.web.dto.GameCardDto;
import com.ua.gamestore.web.dto.GameDetailDto;
import com.ua.gamestore.web.dto.GameRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.hasItems;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GameController.class)
class GameControllerTest {
    private static final String GAMES = "/api/games";
    private static final String VALID_GAME = """
            {"title":"Hades", "studio":"Supergiant Games", "genre":"Roguelite",
             "price":499.00, "releaseYear":2020, "description":"Escape the Underworld.", "platform":"PC"}
            """;
    private static final String INVALID_GAME = """
            {"title":"", "studio":"Supergiant Games", "price":-20}
            """;
    private final GameRequest request = new GameRequest("Hades", "Supergiant Games", "Roguelite",
            new BigDecimal("499.00"), 2020, "Escape the Underworld.", "PC");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GameService service;

    @Test
    void listReturnsGameCards() throws Exception {
        when(service.findAll(null)).thenReturn(List.of(
                new GameCardDto(1L, request.title(), request.genre(), request.price())));

        mockMvc.perform(get(GAMES))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].title").value("Hades"));
    }

    @Test
    void listPassesBothFiltersToService() throws Exception {
        when(service.findAll("Roguelite", "PC")).thenReturn(List.of(
                new GameCardDto(1L, request.title(), request.genre(), request.price())));

        mockMvc.perform(get(GAMES).param("genre", "Roguelite").param("platform", "PC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Hades"));

        verify(service).findAll("Roguelite", "PC");
    }

    @Test
    void getReturnsGameDetails() throws Exception {
        when(service.findById(1L)).thenReturn(details(1L));

        mockMvc.perform(get(GAMES + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.studio").value("Supergiant Games"))
                .andExpect(jsonPath("$.platform").value("PC"));
    }

    @Test
    void missingGameReturnsStructuredNotFound() throws Exception {
        when(service.findById(999L)).thenThrow(new GameNotFoundException(999L));

        expectNotFound(mockMvc.perform(get(GAMES + "/999")));
    }

    @Test
    void validGameReturnsCreatedWithAssignedId() throws Exception {
        when(service.create(request)).thenReturn(details(2L));

        mockMvc.perform(post(GAMES).contentType(MediaType.APPLICATION_JSON).content(VALID_GAME))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.title").value("Hades"));
    }

    @Test
    void updateReturnsGameDetails() throws Exception {
        when(service.update(1L, request)).thenReturn(details(1L));

        mockMvc.perform(put(GAMES + "/1").contentType(MediaType.APPLICATION_JSON).content(VALID_GAME))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.platform").value("PC"));
    }

    @Test
    void updateMissingGameReturnsStructuredNotFound() throws Exception {
        when(service.update(999L, request)).thenThrow(new GameNotFoundException(999L));

        expectNotFound(mockMvc.perform(
                put(GAMES + "/999").contentType(MediaType.APPLICATION_JSON).content(VALID_GAME)));
    }

    @Test
    void deleteReturnsNoContent() throws Exception {
        mockMvc.perform(delete(GAMES + "/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(service).delete(1L);
    }

    @Test
    void deleteMissingGameReturnsStructuredNotFound() throws Exception {
        doThrow(new GameNotFoundException(999L)).when(service).delete(999L);

        expectNotFound(mockMvc.perform(delete(GAMES + "/999")));
    }

    @Test
    void invalidGameReturnsStructuredBadRequest() throws Exception {
        expectBadRequest(mockMvc.perform(post(GAMES)
                .contentType(MediaType.APPLICATION_JSON).content(INVALID_GAME)));

        verifyNoInteractions(service);
    }

    @Test
    void invalidUpdateReturnsStructuredBadRequest() throws Exception {
        expectBadRequest(mockMvc.perform(put(GAMES + "/1")
                .contentType(MediaType.APPLICATION_JSON).content(INVALID_GAME)));

        verifyNoInteractions(service);
    }

    private GameDetailDto details(Long id) {
        return new GameDetailDto(id, request.title(), request.studio(), request.genre(),
                request.price(), request.releaseYear(), request.description(), request.platform());
    }

    private static void expectNotFound(ResultActions result) throws Exception {
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Game with id 999 was not found"))
                .andExpect(jsonPath("$.details").isArray())
                .andExpect(jsonPath("$.details").isEmpty());
    }

    private static void expectBadRequest(ResultActions result) throws Exception {
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Помилка валідації"))
                .andExpect(jsonPath("$.details", hasItems("title: вкажіть назву", "price: ціна має бути додатною")));
    }
}
