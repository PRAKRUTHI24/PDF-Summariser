package com.example.demo.service.impl;

import com.example.demo.service.StorageService;
import org.springframework.stereotype.Service;
import java.io.InputStream;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

@Service
public class StorageServiceImpl implements StorageService {

    // Simulates the object store: Stores file content (byte array) mapped by fileKey
    private final Map<String, byte[]> fileStore = new ConcurrentHashMap<>();

    @Override
    public String saveFile(InputStream inputStream, String userId, String originalFileName) throws IOException {

        // --- 1. Read the entire stream into a byte array ---
        byte[] fileBytes = inputStream.readAllBytes();

        // 2. Check if the stream had content
        if (fileBytes.length == 0) {
            throw new IOException("Input stream was empty.");
        }

        // 3. Generate a unique key and store the bytes
        String fileKey = "document/" + userId + "/" + UUID.randomUUID() + "-" + originalFileName;

        // In a real system: upload fileBytes to S3/GCS using fileKey.
        // For simulation: store in the in-memory map.
        fileStore.put(fileKey, fileBytes);

        System.out.println("File saved to conceptual store with key: " + fileKey + ". Size: " + fileBytes.length + " bytes.");

        return fileKey;
    }

    /**
     * Helper method to retrieve the stored data (needed by a conceptual OCR/Job logic).
     */
    public byte[] getFileContent(String fileKey) {
        return fileStore.get(fileKey);
    }
}