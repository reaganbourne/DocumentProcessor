package com.documentprocessor.document_processor.service;

import com.documentprocessor.document_processor.model.Job;
import com.documentprocessor.document_processor.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class JobWorker {

    private final JobRepository jobRepository;
    private final JobProcessor jobProcessor;

    @Scheduled(fixedDelay = 5000)
    public void processPendingJobs() {
        List<Job> pendingJobs = jobRepository.findByStatus(Job.JobStatus.PENDING);
        log.info("Found {} pending jobs", pendingJobs.size());

        for (Job job : pendingJobs) {
            jobProcessor.processJobAsync(job);  // called from outside — proxy works
        }
    }
}