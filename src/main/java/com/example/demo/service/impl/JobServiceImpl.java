package com.example.demo.service.impl;

import com.example.demo.dto.*;
import com.example.demo.exceptions.ForbiddenException;
import com.example.demo.exceptions.NotFoundException;
import com.example.demo.service.JobService;
import com.example.demo.service.StorageService;
import com.fasterxml.jackson.databind.ObjectMapper;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


@Service
public class JobServiceImpl implements JobService {

    // Simulates a database table for job records (In-Memory for demo)
    private final Map<String, JobRecord> jobStore = new ConcurrentHashMap<>();
    private final Tesseract tesseract; // Tesseract instance
    private static final String OLLAMA_URL = "http://localhost:11434/api/generate";
    private static final String OLLAMA_MODEL = "llama2:latest"; // Use a model you have downloaded
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_2)
            .connectTimeout(Duration.ofSeconds(20))
            .build();
    // Inject the StorageService to retrieve file metadata/content
    private final StorageService storageService;

    // Dependency Injection via constructor
    public JobServiceImpl(Tesseract tesseract, StorageService storageService) {
        this.tesseract = tesseract;
        this.storageService = storageService;
        // Kick off a dummy job for easy testing of status and results
        String dummyJobId = createDummyJob();
        simulateProcessing(dummyJobId);
    }

    // Creates a job that will be used for testing the GET endpoints.
    private String createDummyJob() {
        String jobId = "dummy-job-12345";
        // User ID must match "user-id-456" in AuthServiceImpl
        JobRecord initialRecord = new JobRecord("user-id-456", "dummy-file-key", JobStatus.QUEUED, null, null);
        jobStore.put(jobId, initialRecord);
        return jobId;
    }

    // Simulates the microservices pipeline (OCR and Summarization) asynchronously.
    private void simulateProcessing(String jobId) {
        new Thread(() -> {
            JobRecord currentRecord = jobStore.get(jobId).withStatus(JobStatus.PROCESSING);
            jobStore.put(jobId, currentRecord);
            System.out.println("[Job " + jobId + "] Status: PROCESSING (Starting OCR/Summary)");

            String extractedText = null;
            String generatedSummary = "Summary not available.";
            JobStatus finalStatus = JobStatus.DONE;

            try {
                // 1. Retrieve the file bytes from storage
                String fileKey = currentRecord.fileKey();
                // IMPORTANT: We cast here, assuming StorageService is implemented by StorageServiceImpl
                byte[] fileBytes = ((StorageServiceImpl) storageService).getFileContent(fileKey);

                if (fileBytes == null || fileBytes.length == 0) {
                    throw new IOException("File content not found or empty for key: " + fileKey);
                }

                // 2. Write bytes to a temporary file (Tesseract often requires a file path)
                File tempFile = File.createTempFile("ocr-doc-", ".pdf");
                Files.write(tempFile.toPath(), fileBytes);

                // 3. Perform OCR using Tesseract
                // Tesseract supports PDF input via its PagedIterator.
                extractedText = tesseract.doOCR(tempFile);

                // 4. Clean up temporary file
                tempFile.delete();

                // 5. (Conceptual) Run Summarization on extractedText
                generatedSummary = summarizeText(extractedText);

            } catch (IOException | TesseractException e) {
                System.err.println("[Job " + jobId + "] OCR FAILED: " + e.getMessage());
                extractedText = "OCR Failed: " + e.getMessage();
                generatedSummary = "Processing failed.";
                finalStatus = JobStatus.FAILED;
            } finally {
                // 6. Update final state in the database/jobStore
                JobRecord doneRecord = jobStore.get(jobId)
                        .withStatus(finalStatus)
                        .withTextResult(extractedText)
                        .withSummaryResult(generatedSummary);
                jobStore.put(jobId, doneRecord);
                System.out.println("[Job " + jobId + "] Status: " + finalStatus);
            }
        }).start();
    }
    private String summarizeText(String text) {
        if (text == null || text.trim().isEmpty()) {
            return "Cannot summarize empty text.";
        }

        // Define a system prompt for quality summarization
        String systemPrompt = "You are a professional text summarizer. " +
                "Provide a concise, three-sentence abstractive summary of the following document content: ";

        String fullPrompt = systemPrompt + text;

        try {
            // 1. Build the JSON request object
            OllamaRequest requestBody = new OllamaRequest(OLLAMA_MODEL, fullPrompt);
            String jsonRequest = objectMapper.writeValueAsString(requestBody);

            // 2. Build the HTTP Request
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(OLLAMA_URL))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonRequest))
                    .build();

            // 3. Send the request
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            // 4. Handle the response
            if (response.statusCode() == 200) {
                // Ollama returns the full response object, including the summary
                OllamaResponse ollamaResponse = objectMapper.readValue(response.body(), OllamaResponse.class);
                return "Ollama Summary: " + ollamaResponse.response.trim();
            } else {
                System.err.println("Ollama API failed with status: " + response.statusCode() + " Body: " + response.body());
                return "Summary failed: Ollama HTTP error (" + response.statusCode() + "). Is the service running?";
            }

        } catch (Exception e) {
            System.err.println("Ollama communication error: " + e.getMessage());
            return "Summary failed: Cannot connect to Ollama service (check URL and network).";
        }
    }


    @Override
    public String createJob(String userId, String fileKey) {
        String jobId = UUID.randomUUID().toString();
        JobRecord newRecord = new JobRecord(userId, fileKey, JobStatus.QUEUED, null, null);
        jobStore.put(jobId, newRecord);

        // Send a message to the queue to trigger the OCR/Summary microservices
        // For demo: kick off the simulation for the newly uploaded job
        simulateProcessing(jobId);

        return jobId;
    }

    @Override
    public JobStatus getStatus(String jobId, String requestingUserId) throws ForbiddenException, NotFoundException {
        JobRecord record = jobStore.get(jobId);
        if (record == null) {
            throw new NotFoundException("Job ID " + jobId + " not found.");
        }
        if (!record.ownerId().equals(requestingUserId)) {
            // Authorization check
            throw new ForbiddenException("Access denied. Job does not belong to user.");
        }
        return record.status();
    }

    @Override
    public String getResult(String jobId, String requestingUserId, String resultType) throws ForbiddenException, NotFoundException {
        JobRecord record = jobStore.get(jobId);

        // Authorization and Existence Check
        if (record == null) {
            throw new NotFoundException("Job ID " + jobId + " not found.");
        }
        if (!record.ownerId().equals(requestingUserId)) {
            throw new ForbiddenException("Access denied. Job does not belong to user.");
        }

        // Check if the result is even ready
        if (!record.status().equals(JobStatus.DONE) && !record.status().equals(JobStatus.FAILED)) {
            return null;
        }

        // Return the specific result
        if ("text".equalsIgnoreCase(resultType)) {
            return record.textResult();
        } else if ("summary".equalsIgnoreCase(resultType)) {
            return record.summaryResult();
        }

        return null;
    }
}
