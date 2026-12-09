package com.ua.gamestore.search;

import com.ua.gamestore.domain.Game;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch._types.Refresh;
import org.opensearch.client.opensearch.core.search.Hit;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Objects;

public final class OpenSearchGameIndex implements GameSearchIndex {
    private static final String INDEX = "games";

    private final OpenSearchClient client;

    public OpenSearchGameIndex(OpenSearchClient client) {
        this.client = client;
    }

    @Override
    public void initialize() {
        try {
            if (!client.indices().exists(request -> request.index(INDEX)).value()) {
                client.indices().create(request -> request.index(INDEX)
                        .settings(settings -> settings.numberOfReplicas("0"))
                        .mappings(mapping -> mapping
                                .properties("id", field -> field.long_(number -> number))
                                .properties("title", field -> field.text(text -> text))
                                .properties("studio", field -> field.text(text -> text))
                                .properties("description", field -> field.text(text -> text))));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not initialize the games search index", e);
        }
    }

    @Override
    public void index(Game game) {
        try {
            client.index(request -> request.index(INDEX).id(game.id().toString())
                    .document(GameSearchDocument.from(game)).refresh(Refresh.True));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not index game " + game.id(), e);
        }
    }

    @Override
    public void delete(long id) {
        try {
            client.delete(request -> request.index(INDEX).id(Long.toString(id)).refresh(Refresh.True));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not remove game " + id + " from the index", e);
        }
    }

    @Override
    public List<Long> search(String query) {
        try {
            var response = client.search(request -> request.index(INDEX).size(50)
                    .query(q -> q.multiMatch(match -> match.query(query)
                            .fields("title^3", "studio", "description"))), GameSearchDocument.class);
            return response.hits().hits().stream().map(Hit::source).filter(Objects::nonNull)
                    .map(GameSearchDocument::id).toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not search the games index", e);
        }
    }
}
