package com.example.demo;

import com.example.demo.dto.*;
import com.example.demo.exceptions.ForbiddenException;
import com.example.demo.exceptions.NotFoundException;
import com.example.demo.service.AuthService;
import com.example.demo.service.JobService;
import com.example.demo.service.StorageService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
@RestController
@RequestMapping("/documents")
public class DocumentController {

    private final JobService jobService;
    private final StorageService storageService;
    private final AuthService authService;

    // Dependency Injection via constructor
    public DocumentController(JobService jobService, StorageService storageService, AuthService authService) {
        this.jobService = jobService;
        this.storageService = storageService;
        this.authService = authService;
    }

    /**
     * POST /documents/upload
     * Accepts a PDF file, saves it, and enqueues a processing job.
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UploadResponse> uploadDocument(
            @RequestHeader("Authorization") String authHeader,
            @RequestParam("file") MultipartFile file) {

        // 1. Authentication
        // In a real system, this would be handled by a Spring Security Filter/Interceptor.
        // For this exercise, we simulate the check:
        String userId = authService.authenticateUser(authHeader);
        if (userId == null) {
            // Throwing a Spring exception to get a 401 response
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or missing token.");
        }

        // 2. Storage Abstraction
        // Saves the file to the configured store (local disk or S3/GCS)
        String fileKey;
        try {
            fileKey = storageService.saveFile(file.getInputStream(), userId, file.getOriginalFilename());
        } catch (Exception e) {
            // Log error for observability (failure rate)
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "File storage failed.", e);
        }

        // 3. Processing Pipeline (Asynchronous Queue)
        // Enqueues a job and returns the ID.
        String jobId = jobService.createJob(userId, fileKey);

        // 4. Return job_id and status (HTTP 202 Accepted)
        return ResponseEntity
                .status(HttpStatus.ACCEPTED)
                .body(new UploadResponse(jobId));
    }
    
    //-------------------------------------------------------------------------

    /**
     * GET /documents/status/{jobId}
     * Reports job state.
     */
    @GetMapping("/status/{jobId}")
    public ResponseEntity<StatusResponse> getDocumentStatus(
            @PathVariable String jobId,
            @RequestHeader("Authorization") String authHeader) {

        String userId = authService.authenticateUser(authHeader);
        if (userId == null) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        try {
            JobStatus status = jobService.getStatus(jobId, userId);
            // Observability: Metric for status check latency is tracked within jobService
            return ResponseEntity.ok(new StatusResponse(jobId, status));
        } catch (ForbiddenException e) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to this job.", e);
        } catch (NotFoundException e) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND, "Job ID not found.", e);
        }
    }

    //-------------------------------------------------------------------------

    /**
     * GET /documents/text/{jobId}
     * Returns the full extracted text once available.
     */
    @GetMapping("/text/{jobId}")
    public ResponseEntity<TextResponse> getExtractedText(
            @PathVariable String jobId,
            @RequestHeader("Authorization") String authHeader) {

        String userId = authService.authenticateUser(authHeader);
        if (userId == null) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        // JobService handles auth and checks if text is ready
        String text = jobService.getResult(jobId, userId, "text");
        JobStatus status = jobService.getStatus(jobId, userId);

        if (text == null && status.equals(JobStatus.DONE)) {
             // Job is done, but the text result might be missing (a processing error not marked 'FAILED')
             throw new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND, "Extracted text is not yet available or missing.");
        }

        return ResponseEntity.ok(new TextResponse(jobId, status, text));
    }

    //-------------------------------------------------------------------------

    /**
     * GET /documents/summary/{jobId}
     * Returns the generated summary once available.
     */
    @GetMapping("/summary/{jobId}")
    public ResponseEntity<SummaryResponse> getDocumentSummary(
            @PathVariable String jobId,
            @RequestHeader("Authorization") String authHeader) {

        String userId = authService.authenticateUser(authHeader);
        if (userId == null) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        // JobService handles auth and checks if summary is ready
        String summary = jobService.getResult(jobId, userId, "summary");
        JobStatus status = jobService.getStatus(jobId, userId);

        if (summary == null && status.equals(JobStatus.DONE)) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND, "Summary is not yet available or missing.");
        }

        return ResponseEntity.ok(new SummaryResponse(jobId, status, summary));
    }
}