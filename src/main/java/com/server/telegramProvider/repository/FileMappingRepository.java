package com.server.telegramProvider.repository;

import com.server.telegramProvider.entity.FileMapping;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FileMappingRepository extends JpaRepository<FileMapping, Long> {
    Optional<FileMapping> findByResModelAndResId(String resModel, Long resId);
}