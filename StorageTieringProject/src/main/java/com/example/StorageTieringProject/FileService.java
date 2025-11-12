package com.example.StorageTieringProject;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Instant;

@Service
public class FileService {

    @Autowired
    private FileMetadataRepository fileRepository;

    public static final String STORAGE_DIR = "C:/JavaStorageTest/storage/";


    @Transactional
    public void moveFile(FileMetaData.FileMetadata file, Tier newTier) throws IOException {

        String newPathString = STORAGE_DIR + newTier.name().toLowerCase() + "/" + file.getFileName();
        Path oldPath = Paths.get(file.getFilePath());
        Path newPath = Paths.get(newPathString);

               Files.createDirectories(newPath.getParent());
        Files.move(oldPath, newPath, StandardCopyOption.REPLACE_EXISTING);

        file.setCurrentTier(newTier);
        file.setFilePath(newPathString);
        fileRepository.save(file);

        System.out.println("MOVED file: " + file.getFileName() + " to " + newTier);
    }


    public Tier getTierForPriority(Priority priority) {
        switch (priority) {
            case HIGH:
                return Tier.SSD;
            case MODERATE:
                return Tier.HDD;
            case LOW:
                return Tier.CLOUD;
            default:
                return Tier.CLOUD;
        }
    }

    @Transactional
    public FileMetaData.FileMetadata ingestNewFile(MultipartFile file, Priority priority) throws IOException {

        String fileName = file.getOriginalFilename();
        if (fileName == null || fileName.isBlank()) {
            fileName = "default-filename-" + System.currentTimeMillis();
        }

        Tier initialTier = getTierForPriority(priority);
        String filePathString = STORAGE_DIR + initialTier.name().toLowerCase() + "/" + fileName;
        Path filePath = Paths.get(filePathString);

        Files.createDirectories(filePath.getParent());

        try (var inputStream = file.getInputStream()) {
            Files.copy(inputStream, filePath, StandardCopyOption.REPLACE_EXISTING);
        }

        FileMetaData.FileMetadata metadata = new FileMetaData.FileMetadata(
                fileName,
                filePathString,
                priority,
                initialTier
        );

        return fileRepository.save(metadata);
    }
}