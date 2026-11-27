package com.server.telegramProvider.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.server.telegramProvider.config.TelegramProperties;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
public class TelegramStorageService {

    private final TelegramProperties telegramProperties;
    private final RestTemplate restTemplate;

    public TelegramStorageService(TelegramProperties telegramProperties) {
        this.telegramProperties = telegramProperties;
        this.restTemplate = new RestTemplate();
    }

    public String uploadToChannel(MultipartFile file) throws IOException {
        String url = "https://api.telegram.org/bot" + telegramProperties.getBotToken() + "/sendDocument";

        String filename = file.getOriginalFilename() != null ? file.getOriginalFilename() : "upload.bin";

        ByteArrayResource resource = new ByteArrayResource(file.getBytes()) {
            @Override
            public String getFilename() {
                return filename;
            }
        };

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("chat_id", telegramProperties.getChatId());
        body.add("document", resource);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        ResponseEntity<JsonNode> response = restTemplate.postForEntity(
                url,
                new HttpEntity<>(body, headers),
                JsonNode.class
        );

        JsonNode responseBody = response.getBody();
        if (!response.getStatusCode().is2xxSuccessful() || responseBody == null || !responseBody.path("ok").asBoolean(false)) {
            throw new IllegalStateException("Telegram upload failed: " + responseBody);
        }

        JsonNode fileIdNode = responseBody.path("result").path("document").path("file_id");
        if (fileIdNode.isMissingNode() || fileIdNode.asText().isBlank()) {
            throw new IllegalStateException("Telegram response missing document.file_id: " + responseBody);
        }

        return fileIdNode.asText();
    }

    public byte[] downloadFromTelegram(String telegramFileId) {
        String getFileUrl = "https://api.telegram.org/bot" + telegramProperties.getBotToken() + "/getFile?file_id=" + telegramFileId;
        ResponseEntity<JsonNode> infoResponse = restTemplate.getForEntity(getFileUrl, JsonNode.class);

        JsonNode infoBody = infoResponse.getBody();
        if (!infoResponse.getStatusCode().is2xxSuccessful() || infoBody == null || !infoBody.path("ok").asBoolean(false)) {
            throw new IllegalStateException("Failed to resolve Telegram file_path: " + infoBody);
        }

        JsonNode filePathNode = infoBody.path("result").path("file_path");
        if (filePathNode.isMissingNode() || filePathNode.asText().isBlank()) {
            throw new IllegalStateException("Telegram file_path is missing");
        }

        String downloadUrl = "https://api.telegram.org/file/bot" + telegramProperties.getBotToken() + "/" + filePathNode.asText();
        ResponseEntity<byte[]> fileResponse = restTemplate.getForEntity(downloadUrl, byte[].class);

        if (!fileResponse.getStatusCode().is2xxSuccessful() || fileResponse.getBody() == null) {
            throw new IllegalStateException("Failed to download bytes from Telegram");
        }

        return fileResponse.getBody();
    }
}