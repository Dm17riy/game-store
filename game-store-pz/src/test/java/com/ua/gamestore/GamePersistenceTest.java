package com.ua.gamestore;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ua.gamestore.repository.jpa.GameJpaRepository;
import com.ua.gamestore.repository.mongo.ReviewRepository;
import com.ua.gamestore.service.GameService;
import com.ua.gamestore.web.dto.GameRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class GamePersistenceTest {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private GameJpaRepository jpa;
    @Autowired
    private ReviewRepository reviews;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private GameService games;

    @Autowired
    private MockMvc mvc;

    @Container
    @ServiceConnection
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7");

    @BeforeEach
    void clearDatabase() {
        reviews.deleteAll();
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

    @Test
    void pageReturnsSortedGamesAndMetadata() throws Exception {
        for (int i = 1; i <= 25; i++) {
            games.create(request(String.format("Game %02d", i)));
        }

        mvc.perform(get("/api/games/page").param("page", "0").param("size", "10").param("sort", "title,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(10))
                .andExpect(jsonPath("$.content[0].title").value("Game 25"))
                .andExpect(jsonPath("$.totalElements").value(25))
                .andExpect(jsonPath("$.totalPages").value(3));
        mvc.perform(get("/api/games/page").param("page", "1").param("size", "10")
                        .param("sort", "title,desc").param("genre", "roguelite").param("platform", "pc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Game 15"));
        mvc.perform(get("/api/games/page").param("genre", "strategy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void sqlViewAndFunctionReadTheCatalog() throws Exception {
        games.create(request("Hades"));
        games.create(new GameRequest("Terraria", "Re-Logic", "Sandbox",
                new BigDecimal("229.00"), 2011, "Explore caves", "PC"));

        mvc.perform(get("/api/games/affordable"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Terraria"));
        mvc.perform(get("/api/games/count-by-genre").param("genre", "SANDBOX"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1));
    }

    @Test
    void fullTextSearchTracksInsertsAndUpdates() throws Exception {
        var game = games.create(new GameRequest("Moon Miner", "Studio", "Adventure",
                new BigDecimal("299.00"), 2024, "Explore lunar caverns", "PC"));
        games.create(request("Hades"));

        mvc.perform(get("/api/games/search").param("q", "LUNAR caverns"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Moon Miner"));

        games.update(game.id(), new GameRequest("Moon Miner", "Studio", "Adventure",
                new BigDecimal("299.00"), 2024, "Explore orbital stations", "PC"));
        mvc.perform(get("/api/games/search").param("q", "caverns"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/games/search").param("q", "stations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Moon Miner"));
    }

    @Test
    void reviewsAreStoredInMongoAndScopedToTheGame() throws Exception {
        var game = games.create(request("Hades"));
        var otherGame = games.create(request("Hades II"));
        String url = "/api/games/" + game.id() + "/reviews";

        var created = mvc.perform(post(url).contentType("application/json")
                        .content("""
                                {"author":"Ira","rating":5,"text":"Great combat"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.gameId").value(game.id().intValue()))
                .andReturn();
        String id = json.readTree(created.getResponse().getContentAsString()).get("id").asText();

        assertThat(reviews.findById(id)).isPresent();
        mvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].text").value("Great combat"));
        mvc.perform(get("/api/games/" + otherGame.id() + "/reviews/" + id))
                .andExpect(status().isNotFound());
        mvc.perform(put(url + "/" + id).contentType("application/json")
                        .content("""
                                {"author":"Ira","rating":4,"text":"Great story"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").value(4));
        mvc.perform(get(url + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Great story"));
        mvc.perform(delete(url + "/" + id)).andExpect(status().isNoContent());
        assertThat(reviews.findById(id)).isEmpty();
    }

    @Test
    void reviewsRequireExistingGameAndValidRating() throws Exception {
        mvc.perform(post("/api/games/999999/reviews").contentType("application/json")
                        .content("""
                                {"author":"Ira","rating":5,"text":"Great combat"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        var game = games.create(request("Hades"));
        mvc.perform(post("/api/games/" + game.id() + "/reviews").contentType("application/json")
                        .content("""
                                {"author":"Ira","rating":6,"text":"Great combat"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0]").exists());
        assertThat(reviews.count()).isZero();
    }

    private static GameRequest request(String title) {
        return new GameRequest(title, "Supergiant Games", "Roguelite",
                new BigDecimal("499.00"), 2020, "Escape the Underworld", "PC");
    }
}
