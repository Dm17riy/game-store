package com.ua.gamestore.repository.jpa;

import com.ua.gamestore.domain.Game;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
class GameRepositoryDataJpaTest {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private GameJpaRepository games;

    @Autowired
    private TestEntityManager entities;

    @BeforeEach
    void clearSeedData() {
        games.deleteAllInBatch();
    }

    @Test
    void pagesReturnSortedRowsAndTotalCount() {
        for (int i = 1; i <= 25; i++) {
            addGame("Game %02d".formatted(i), "", "Adventure", "PC");
        }

        var first = games.findPage("", "", PageRequest.of(0, 10, Sort.by("title").descending()));
        var second = games.findPage("", "", PageRequest.of(1, 10, Sort.by("title").descending()));

        assertThat(first.getContent()).hasSize(10);
        assertThat(first.getContent().getFirst().title()).isEqualTo("Game 25");
        assertThat(first.getTotalElements()).isEqualTo(25);
        assertThat(first.getTotalPages()).isEqualTo(3);
        assertThat(second.getContent()).hasSize(10);
        assertThat(second.getContent().getFirst().title()).isEqualTo("Game 15");
    }

    @Test
    void pageFiltersByGenreAndPlatformIgnoringCase() {
        addGame("Orbit", "", "Adventure", "PC");
        addGame("Skyline", "", "Adventure", "Switch");
        addGame("Grid", "", "Strategy", "PC");
        var page = PageRequest.of(0, 10, Sort.by("title"));

        assertThat(games.findPage("", "pc", page).getContent())
                .extracting(Game::title).containsExactly("Grid", "Orbit");
        assertThat(games.findPage("adventure", "pc", page).getContent())
                .extracting(Game::title).containsExactly("Orbit");
    }

    @Test
    void searchMatchesWholeWordsAndRequiresAllQueryTerms() {
        addGame("Moon Landing", "Explore the lunar surface", "Adventure", "PC");
        addGame("Moon Colony", "Build a base", "Strategy", "PC");
        addGame("Moonlight", "Explore the lunar surface", "Adventure", "PC");

        assertThat(games.searchFullText("moon"))
                .extracting(Game::title).containsExactly("Moon Landing", "Moon Colony");
        assertThat(games.searchFullText("moon lunar"))
                .extracting(Game::title).containsExactly("Moon Landing");
        assertThat(games.searchFullText("moo")).isEmpty();
    }

    @Test
    void searchOrdersMoreFrequentMatchesFirst() {
        addGame("First Expedition", "nebula", "Adventure", "PC");
        addGame("Second Expedition", "nebula nebula nebula", "Adventure", "PC");

        assertThat(games.searchFullText("nebula"))
                .extracting(Game::title).containsExactly("Second Expedition", "First Expedition");
    }

    private void addGame(String title, String description, String genre, String platform) {
        entities.persistAndFlush(new Game(null, title, "Test Studio", genre,
                new BigDecimal("100.00"), 2024, description, platform));
    }
}
