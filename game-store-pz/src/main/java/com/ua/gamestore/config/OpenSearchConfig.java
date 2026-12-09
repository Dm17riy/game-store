package com.ua.gamestore.config;

import com.ua.gamestore.repository.GameRepository;
import com.ua.gamestore.search.GameSearchIndex;
import com.ua.gamestore.search.OpenSearchGameIndex;
import org.apache.hc.core5.http.HttpHost;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.transport.OpenSearchTransport;
import org.opensearch.client.transport.httpclient5.ApacheHttpClient5TransportBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "gamestore.opensearch.enabled", havingValue = "true")
public class OpenSearchConfig {
    @Bean(destroyMethod = "close")
    OpenSearchTransport openSearchTransport(
            @Value("${gamestore.opensearch.host}") String host,
            @Value("${gamestore.opensearch.port}") int port,
            @Value("${gamestore.opensearch.scheme}") String scheme) {
        return ApacheHttpClient5TransportBuilder.builder(new HttpHost(scheme, host, port)).build();
    }

    @Bean
    OpenSearchClient openSearchClient(OpenSearchTransport transport) {
        return new OpenSearchClient(transport);
    }

    @Bean
    GameSearchIndex gameSearchIndex(OpenSearchClient client) {
        return new OpenSearchGameIndex(client);
    }

    @Bean
    ApplicationRunner indexCatalog(GameRepository games, GameSearchIndex index) {
        return args -> {
            index.initialize();
            games.findAll().forEach(index::index);
        };
    }
}
