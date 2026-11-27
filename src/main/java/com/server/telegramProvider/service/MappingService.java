package com.server.telegramProvider.service;

import com.server.telegramProvider.entity.FileMapping;
import com.server.telegramProvider.repository.FileMappingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.util.Optional;

@Service
public class MappingService {

    private final FileMappingRepository repository;

    public MappingService(FileMappingRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void upsertMapping(String resModel, Long resId, String fileName, String contentType, String telegramFileId) {
        FileMapping mapping = repository.findByResModelAndResId(resModel, resId)
                .orElseGet(FileMapping::new);

        mapping.setResModel(resModel);
        mapping.setResId(resId);
        mapping.setFileName(fileName);
        mapping.setContentType(contentType);
        mapping.setTelegramFileId(telegramFileId);

        repository.save(mapping);
    }

    @Transactional(readOnly = true)
    public Optional<FileMapping> findMapping(String resModel, Long resId) {
        return repository.findByResModelAndResId(resModel, resId);
    }
}