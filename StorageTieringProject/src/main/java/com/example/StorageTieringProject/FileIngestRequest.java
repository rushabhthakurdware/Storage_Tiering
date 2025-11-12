package com.example.StorageTieringProject;

public class FileIngestRequest {

    private String fileName;
    private Priority priority;

    // Getters and Setters
    public String getFileName() {
        return fileName;
    }
    public void setFileName(String fileName) {
        this.fileName = fileName;
    }
    public Priority getPriority() {
        return priority;
    }
    public void setPriority(Priority priority) {
        this.priority = priority;
    }
}