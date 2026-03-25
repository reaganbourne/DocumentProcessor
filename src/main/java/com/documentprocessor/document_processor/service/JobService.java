package com.documentprocessor.document_processor.service;

import com.documentprocessor.document_processor.model.Job;
import com.documentprocessor.document_processor.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class JobService {

    private final JobRepository jobRepository;

    public Job submitJob(String type, String inputText) {
        Job job = Job.builder()
                .type(type)
                .inputText(inputText)
                .status(Job.JobStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        return jobRepository.save(job);
    }

    public Optional<Job> getJob(String id) {
        return jobRepository.findById(id);
    }

    public List<Job> getJobs(Job.JobStatus status) {
        return status != null
                ? jobRepository.findByStatus(status)
                : jobRepository.findAll();
    }
}