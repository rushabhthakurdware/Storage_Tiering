package com.example.StorageTieringProject;

import jakarta.persistence.*;
import java.time.Instant;
public class FileMetaData {


    @Entity
    @Table(name = "file_metadata")
    public static class FileMetadata {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @Column(nullable = false)
        private String fileName;

        @Column(nullable = false)
        private String filePath; // e.g., "storage/ssd/myFile.txt"

        @Enumerated(EnumType.STRING)
        @Column(nullable = false)
        private Priority priority;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false)
        private Tier currentTier;

        private int accessCountSinceLastCheck;

        private Instant lastChecked;


        public FileMetadata() {
            // Default constructor for JPA
        }

        public FileMetadata(String fileName, String filePath, Priority priority, Tier currentTier) {
            this.fileName = fileName;
            this.filePath = filePath;
            this.priority = priority;
            this.currentTier = currentTier;
            this.accessCountSinceLastCheck = 0;
            this.lastChecked = Instant.now(); // Set a default value
        }


        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getFileName() {
            return fileName;
        }

        public void setFileName(String fileName) {
            this.fileName = fileName;
        }

        public String getFilePath() {
            return filePath;
        }

        public void setFilePath(String filePath) {
            this.filePath = filePath;
        }

        public Priority getPriority() {
            return priority;
        }

        public void setPriority(Priority priority) {
            this.priority = priority;
        }

        public Tier getCurrentTier() {
            return currentTier;
        }

        public void setCurrentTier(Tier currentTier) {
            this.currentTier = currentTier;
        }

        public int getAccessCountSinceLastCheck() {
            return accessCountSinceLastCheck;
        }

        public void setAccessCountSinceLastCheck(int accessCountSinceLastCheck) {
            this.accessCountSinceLastCheck = accessCountSinceLastCheck;
        }

        public void incrementAccessCount() {
            this.accessCountSinceLastCheck++;
        }

        public Instant getLastChecked() {
            return lastChecked;
        }

        public void setLastChecked(Instant lastChecked) {
            this.lastChecked = lastChecked;
        }
    }
}
