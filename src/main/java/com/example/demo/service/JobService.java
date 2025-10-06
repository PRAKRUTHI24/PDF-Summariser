package com.example.demo.service;

import com.example.demo.dto.JobStatus;
import com.example.demo.exceptions.ForbiddenException;
import com.example.demo.exceptions.NotFoundException;

public interface JobService {
    // Enqueues the job (sends message to Kafka/RabbitMQ)
    String createJob(String userId, String fileKey); 
    
    // Checks job existence and authorization
    JobStatus getStatus(String jobId, String requestingUserId) throws ForbiddenException, NotFoundException;
    
    // Checks job existence, authorization, and retrieves the result from DB/Object Store
    String getResult(String jobId, String requestingUserId, String resultType) throws ForbiddenException, NotFoundException;
}