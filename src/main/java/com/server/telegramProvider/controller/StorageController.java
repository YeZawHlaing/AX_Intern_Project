package com.server.telegramProvider.controller;

import com.server.telegramProvider.entity.FileMapping;
import com.server.telegramProvider.service.MappingService;
import com.server.telegramProvider.service.TelegramStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriComponentsBuilder;


import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api")
public class StorageController {

    private final TelegramStorageService telegramStorageService;
    private final MappingService mappingService;

    @Value("${middleware.base.url:http://localhost:8080}")
    private String middlewareBaseUrl;

    public StorageController(TelegramStorageService telegramStorageService, MappingService mappingService) {
        this.telegramStorageService = telegramStorageService;
        this.mappingService = mappingService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> upload(
            @RequestParam("res_model") String resModel,
            @RequestParam("res_id") Long resId,
            @RequestParam("file") MultipartFile file) {
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Uploaded file is empty"));
            }

            String telegramFileId = telegramStorageService.uploadToChannel(file);
            String fileName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "file";
            String contentType = file.getContentType() != null ? file.getContentType() : MediaType.APPLICATION_OCTET_STREAM_VALUE;

            mappingService.upsertMapping(resModel, resId, fileName, contentType, telegramFileId);

            String proxyUrl = UriComponentsBuilder.fromHttpUrl(middlewareBaseUrl)
                    .path("/api/image")
                    .queryParam("model", resModel)
                    .queryParam("id", resId)
                    .toUriString();

            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "file_url", proxyUrl,
                    "res_model", resModel,
                    "res_id", resId
            ));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("status", "error", "message", ex.getMessage()));
        }
    }

    @GetMapping("/image")
    public ResponseEntity<byte[]> getImage(
            @RequestParam("model") String model,
            @RequestParam("id") Long id) {
        Optional<FileMapping> mappingOpt = mappingService.findMapping(model, id);
        if (mappingOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        try {
            FileMapping mapping = mappingOpt.get();
            byte[] bytes = telegramStorageService.downloadFromTelegram(mapping.getTelegramFileId());

            MediaType mediaType;
            try {
                mediaType = mapping.getContentType() != null
                        ? MediaType.parseMediaType(mapping.getContentType())
                        : MediaType.APPLICATION_OCTET_STREAM;
            } catch (Exception e) {
                mediaType = MediaType.APPLICATION_OCTET_STREAM;
            }

            return ResponseEntity.ok()
                    .contentType(mediaType)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + (mapping.getFileName() != null ? mapping.getFileName() : "file") + "\"")
                    .body(bytes);
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).build();
        }
    }
}
