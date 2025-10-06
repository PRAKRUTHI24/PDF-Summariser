package com.example.demo.dto;

import com.example.demo.dto.JobStatus;

/**
 * Represents the data stored in the DB for each job.
 * Defined as a class with the "Wither" pattern for immutability.
 */
public class JobRecord {
    private final String ownerId;
    private final String fileKey;
    private final JobStatus status;
    private final String textResult;
    private final String summaryResult;

    // Constructor to initialize all fields
    public JobRecord(String ownerId, String fileKey, JobStatus status, String textResult, String summaryResult) {
        this.ownerId = ownerId;
        this.fileKey = fileKey;
        this.status = status;
        this.textResult = textResult;
        this.summaryResult = summaryResult;
    }

    // --- Getter methods (accessors) ---
    public String ownerId() { return ownerId; }
    public String fileKey() { return fileKey; }
    public JobStatus status() { return status; }
    public String textResult() { return textResult; }
    public String summaryResult() { return summaryResult; }


    // --- "Wither" methods (Return a NEW instance with one field changed) ---

    public JobRecord withStatus(JobStatus newStatus) {
        return new JobRecord(this.ownerId, this.fileKey, newStatus, this.textResult, this.summaryResult);
    }

    public JobRecord withTextResult(String newTextResult) {
        return new JobRecord(this.ownerId, this.fileKey, this.status, newTextResult, this.summaryResult);
    }

    public JobRecord withSummaryResult(String newSummaryResult) {
        return new JobRecord(this.ownerId, this.fileKey, this.status, this.textResult, newSummaryResult);
    }
}