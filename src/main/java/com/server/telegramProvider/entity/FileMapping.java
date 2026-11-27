package com.server.telegramProvider.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(
        name = "file_mappings",
        uniqueConstraints = @UniqueConstraint(name = "uk_res_model_res_id", columnNames = {"res_model", "res_id"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileMapping {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "res_model", nullable = false, length = 128)
    private String resModel;

    @Column(name = "res_id", nullable = false)
    private Long resId;

    @Column(name = "file_name", length = 255)
    private String fileName;

    @Column(name = "content_type", length = 128)
    private String contentType;

    @Column(name = "telegram_file_id", nullable = false, length = 512)
    private String telegramFileId;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    protected void touchTimestamp() {
        this.updatedAt = Instant.now();
    }
}
