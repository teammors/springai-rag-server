package com.xteammors.comm.rag.controller;

import com.xteammors.comm.rag.service.upload.FileUploadService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/files")
@CrossOrigin(origins = "*")
public class FileUploadController {

    private static final Logger log = LoggerFactory.getLogger(FileUploadController.class);

    private final FileUploadService fileUploadService;

    public FileUploadController(FileUploadService fileUploadService) {
        this.fileUploadService = fileUploadService;
    }

    @PostMapping("/upload")
    public ResponseEntity<?> uploadFile(@RequestParam("file") MultipartFile file) {
        try {
            Map<String, Object> result = fileUploadService.uploadAndProcess(file);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("upload faild", e);
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage(), "status", "error"));
        }
    }

    @PostMapping("/batch-upload")
    public ResponseEntity<?> batchUpload(@RequestParam("files") List<MultipartFile> files) {
        try {
            List<Map<String, Object>> results = fileUploadService.batchUpload(files);
            return ResponseEntity.ok(results);
        } catch (Exception e) {
            log.error("batch upload faild", e);
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage(), "status", "error"));
        }
    }
}