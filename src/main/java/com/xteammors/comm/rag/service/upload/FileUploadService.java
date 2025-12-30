package com.xteammors.comm.rag.service.upload;

import com.xteammors.comm.rag.config.FileUploadConfig;
import com.xteammors.comm.rag.service.document.DocumentParser;
import com.xteammors.comm.rag.service.vector.VectorStoreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class FileUploadService {

    private static final Logger log = LoggerFactory.getLogger(FileUploadService.class);

    private final FileUploadConfig uploadConfig;
    private final DocumentParser documentParser;
    private final VectorStoreService vectorStoreService;

    public FileUploadService(FileUploadConfig uploadConfig, DocumentParser documentParser, VectorStoreService vectorStoreService) {
        this.uploadConfig = uploadConfig;
        this.documentParser = documentParser;
        this.vectorStoreService = vectorStoreService;
    }

    // 在uploadAndProcess方法中，添加更详细的错误处理
    public Map<String, Object> uploadAndProcess(MultipartFile file) throws IOException {
        try {
            // 1. 验证文件
            validateFile(file);

            // 2. 保存文件到本地（可选）
            String savedPath = saveFileLocally(file);

            // 3. 解析文档
            String content = documentParser.parseDocument(file);

            // 4. 分割成chunks
            List<String> chunks = documentParser.splitIntoChunks(content, 1000, 100);

            // 5. 构建元数据
            List<Map<String, Object>> metadataList = new ArrayList<>();
            for (int i = 0; i < chunks.size(); i++) {
                Map<String, Object> metadata = new HashMap<>();
                metadata.put("filename", file.getOriginalFilename());
                metadata.put("chunk_index", i);
                metadata.put("total_chunks", chunks.size());
                metadata.put("file_size", file.getSize());
                metadata.put("content_type", file.getContentType());
                metadata.put("upload_time", LocalDateTime.now().toString());
                metadata.put("saved_path", savedPath);
                metadataList.add(metadata);
            }

            // 6. 存储到向量数据库（失败将自动降级并持久化到Redis）
            vectorStoreService.addDocuments(chunks, metadataList);

            // 7. 返回结果
            Map<String, Object> result = new HashMap<>();
            result.put("filename", file.getOriginalFilename());
            result.put("chunks_count", chunks.size());
            result.put("content_length", content.length());
            result.put("saved_path", savedPath);
            result.put("status", "success");

            log.info("文件处理完成: {}, 分割成 {} 个chunks", file.getOriginalFilename(), chunks.size());

            return result;
        } catch (Exception e) {
            log.error("文件处理失败: {}", file.getOriginalFilename(), e);
            throw new IOException("文件处理失败: " + e.getMessage(), e);
        }
    }

    /**
     * 批量上传
     */
    public List<Map<String, Object>> batchUpload(List<MultipartFile> files) throws IOException {
        List<Map<String, Object>> results = new ArrayList<>();

        for (MultipartFile file : files) {
            try {
                Map<String, Object> result = uploadAndProcess(file);
                results.add(result);
            } catch (Exception e) {
                log.error("处理文件失败: {}", file.getOriginalFilename(), e);
                Map<String, Object> errorResult = new HashMap<>();
                errorResult.put("filename", file.getOriginalFilename());
                errorResult.put("status", "error");
                errorResult.put("error", e.getMessage());
                results.add(errorResult);
            }
        }

        return results;
    }

    /**
     * 验证文件
     */
    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("文件不能为空");
        }

        if (file.getSize() > uploadConfig.getMaxSize()) {
            throw new IllegalArgumentException("文件大小不能超过 " + uploadConfig.getMaxSize() / 1024 / 1024 + "MB");
        }

        String filename = file.getOriginalFilename();
        String extension = getFileExtension(filename);

        if (!uploadConfig.getAllowedExtensions().contains(extension.toLowerCase())) {
            throw new IllegalArgumentException("不支持的文件格式: " + extension +
                    ", 支持的格式: " + uploadConfig.getAllowedExtensions());
        }
    }

    /**
     * 保存文件到本地
     */
    private String saveFileLocally(MultipartFile file) throws IOException {
        Path uploadDir = Paths.get(uploadConfig.getStorageLocation());
        if (!Files.exists(uploadDir)) {
            Files.createDirectories(uploadDir);
        }

        String originalFilename = file.getOriginalFilename();
        String filename = UUID.randomUUID().toString() + getFileExtension(originalFilename);
        Path filePath = uploadDir.resolve(filename);

        file.transferTo(filePath);

        return filePath.toString();
    }

    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf("."));
    }
}
