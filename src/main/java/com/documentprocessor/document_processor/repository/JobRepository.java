package com.documentprocessor.document_processor.repository;

import com.documentprocessor.document_processor.model.Job;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface JobRepository extends JpaRepository<Job, String> {
    List<Job> findByStatus(Job.JobStatus status);
}