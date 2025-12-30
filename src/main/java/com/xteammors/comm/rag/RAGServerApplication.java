package com.xteammors.comm.rag;

import com.xteammors.comm.rag.service.ValidationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

@SpringBootApplication
public class RAGServerApplication {

    private static final Logger log = LoggerFactory.getLogger(RAGServerApplication.class);

    private final ValidationService validationService;

    public RAGServerApplication(ValidationService validationService) {
        this.validationService = validationService;
    }

    public static void main(String[] args) {
        SpringApplication.run(RAGServerApplication.class, args);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        log.info("RAG服务启动完成，开始验证DeepSeek API连接...");

        boolean connected = validationService.validateDeepSeekConnection();
        if (connected) {
            log.info("✅ DeepSeek API连接成功");
        } else {
            log.warn("⚠️ DeepSeek API连接失败，请检查配置");
        }

        log.info("RAG服务已启动，访问地址: http://localhost:8080/api/rag");
    }
}