package com.example.demo.service;

import java.io.InputStream;
import java.io.IOException;

public interface StorageService {
    // The implementation would swap between LocalFilesystem and AWS S3/GCS.
    String saveFile(InputStream inputStream, String userId, String originalFileName) throws IOException;
    // ... potentially methods for retrieval
}