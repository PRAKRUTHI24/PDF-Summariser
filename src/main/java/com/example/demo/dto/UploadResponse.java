package com.example.demo.dto;

public record UploadResponse(String jobId, JobStatus status) {
    public UploadResponse(String jobId) {
        this(jobId, JobStatus.QUEUED);
    }
}