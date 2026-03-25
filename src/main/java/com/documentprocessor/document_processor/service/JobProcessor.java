package com.documentprocessor.document_processor.service;

import com.documentprocessor.document_processor.model.Job;
import com.documentprocessor.document_processor.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class JobProcessor {

    private final JobRepository jobRepository;
    private final ClaudeService claudeService;

    @Async
    public void processJobAsync(Job job) {
        log.info("[Thread: {}] Picking up job: {} of type: {}",
                Thread.currentThread().getName(), job.getId(), job.getType());
        markAsRunning(job);

        try {
            String result = claudeService.process(job);
            markAsCompleted(job, result);
            log.info("[Thread: {}] Completed job: {}",
                    Thread.currentThread().getName(), job.getId());
        } catch (Exception e) {
            markAsFailed(job, e.getMessage());
            log.error("[Thread: {}] Failed job: {} reason: {}",
                    Thread.currentThread().getName(), job.getId(), e.getMessage());
        }
    }

    private void markAsRunning(Job job) {
        job.setStatus(Job.JobStatus.RUNNING);
        job.setUpdatedAt(LocalDateTime.now());
        jobRepository.save(job);
    }

    private void markAsCompleted(Job job, String result) {
        job.setStatus(Job.JobStatus.COMPLETED);
        job.setResult(result);
        job.setUpdatedAt(LocalDateTime.now());
        jobRepository.save(job);
    }

    private void markAsFailed(Job job, String reason) {
        job.setStatus(Job.JobStatus.FAILED);
        job.setResult(reason);
        job.setUpdatedAt(LocalDateTime.now());
        jobRepository.save(job);
    }
}