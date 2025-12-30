package com.xteammors.comm.rag.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class VectorStoreConfig {

    private static final Logger log = LoggerFactory.getLogger(VectorStoreConfig.class);

    @Bean
    @Primary
    public VectorStore simpleVectorStore(EmbeddingModel embeddingModel) {
        log.info("Using SimpleVectorStore (In-Memory) with File Persistence as local Redis lacks RediSearch module.");
        SimpleVectorStore vectorStore = SimpleVectorStore.builder(embeddingModel).build();
        
        java.io.File storeFile = new java.io.File("vector_store.json");
        if (storeFile.exists()) {
            log.info("Loading existing vector store from file: {}", storeFile.getAbsolutePath());
            vectorStore.load(storeFile);
        }
        
        return vectorStore;
    }

    /*
    // Redis Vector Store requires Redis Stack (with RediSearch module).
    // Enabling this requires a Redis instance with RediSearch.
    @Bean
    public VectorStore customVectorStore(RedisProperties redisProperties, EmbeddingModel embeddingModel) {
        String host = redisProperties.getHost();
        int port = redisProperties.getPort();
        String password = redisProperties.getPassword();
        String user = StringUtils.hasText(redisProperties.getUsername()) ? redisProperties.getUsername() : "default";

        try {
            URI uri;
            if (StringUtils.hasText(password)) {
                uri = new URI("redis", user + ":" + password, host, port, null, null, null);
            } else {
                uri = new URI("redis", null, host, port, null, null, null);
            }

            JedisPooled jedis = new JedisPooled(uri);

            return RedisVectorStore.builder(jedis, embeddingModel)
                    .indexName("rag-index")
                    .prefix("rag:")
                    .initializeSchema(true)
                    .build();
        } catch (java.net.URISyntaxException e) {
            throw new RuntimeException("Invalid Redis URI", e);
        }
    }
    */
}
