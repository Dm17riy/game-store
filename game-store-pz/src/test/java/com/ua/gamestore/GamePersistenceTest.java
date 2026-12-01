package com.ua.gamestore;

import com.ua.gamestore.repository.jpa.GameJpaRepository;
import com.ua.gamestore.service.GameService;
import com.ua.gamestore.web.dto.GameRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class GamePersistenceTest {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private GameJpaRepository jpa;
    @Autowired
    private GameService games;

    @BeforeEach
    void clearDatabase() {
        jpa.deleteAllInBatch();
    }

    @Test
    void gameCrudUsesPostgresAcrossTransactions() {
        var created = games.create(request("Hades"));
        assertThat(jpa.findById(created.id())).isPresent();
        assertThat(games.findById(created.id()).title()).isEqualTo("Hades");

        games.update(created.id(), request("Hades II"));
        assertThat(jpa.findById(created.id()).orElseThrow().title()).isEqualTo("Hades II");

        games.delete(created.id());
        assertThat(jpa.findById(created.id())).isEmpty();
    }

    private static GameRequest request(String title) {
        return new GameRequest(title, "Supergiant Games", "Roguelite",
                new BigDecimal("499.00"), 2020, "Escape the Underworld", "PC");
    }
}
