package com.documentprocessor.document_processor.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "jobs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String type;        // "SUMMARIZE", "SENTIMENT", "KEYWORD_EXTRACT"

    @Column(columnDefinition = "TEXT")
    private String inputText;   // the document text the user submits

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JobStatus status;   // PENDING, RUNNING, COMPLETED, FAILED

    @Column(columnDefinition = "TEXT")
    private String result;      // what Claude returns after processing

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public enum JobStatus {
        PENDING, RUNNING, COMPLETED, FAILED
    }
}