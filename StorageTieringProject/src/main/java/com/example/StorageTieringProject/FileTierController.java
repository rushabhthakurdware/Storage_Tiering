package com.example.StorageTieringProject;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;



@RestController
@RequestMapping("/api/files") // All endpoints in this class start with /api/files
public class FileTierController {

    @Autowired
    private FileService fileService;

    @Autowired
    private FileMetadataRepository fileRepository;







    @PostMapping("/ingest")
    public ResponseEntity<?> ingestFile(@RequestParam("file") MultipartFile file,
                                        @RequestParam("priority") Priority priority) {

        if (file.isEmpty()) {
            return new ResponseEntity<>("File is empty", HttpStatus.BAD_REQUEST);
        }

        try {
            FileMetaData.FileMetadata savedFile = fileService.ingestNewFile(file, priority);
            return new ResponseEntity<>(savedFile, HttpStatus.CREATED);

        } catch (IOException e) {
            return new ResponseEntity<>("Error saving file: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }


    @GetMapping("/access/{id}")
    public ResponseEntity<?> accessFile(@PathVariable Long id) {

        Optional<FileMetaData.FileMetadata> fileOpt = fileRepository.findById(id);

        if (fileOpt.isEmpty()) {
            return new ResponseEntity<>("File not found", HttpStatus.NOT_FOUND);
        }

        FileMetaData.FileMetadata file = fileOpt.get();


        file.incrementAccessCount();
        fileRepository.save(file);

        return ResponseEntity.ok("File " + file.getFileName() + " accessed. New count: " + file.getAccessCountSinceLastCheck());
    }


    @PutMapping("/{id}/priority")
    public ResponseEntity<?> updatePriority(@PathVariable Long id, @RequestBody PriorityUpdateRequest request) {

        Optional<FileMetaData.FileMetadata> fileOpt = fileRepository.findById(id);
        if (fileOpt.isEmpty()) {
            return new ResponseEntity<>("File not found", HttpStatus.NOT_FOUND);
        }

        FileMetaData.FileMetadata file = fileOpt.get();
        file.setPriority(request.getNewPriority());

        if (request.getNewPriority() == Priority.HIGH && file.getCurrentTier() != Tier.SSD) {
            try {
                fileService.moveFile(file, Tier.SSD);
            } catch (IOException e) {
                return new ResponseEntity<>("Error moving file to SSD: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }

        fileRepository.save(file);

        return ResponseEntity.ok("Priority updated for " + file.getFileName() + ". New priority: " + file.getPriority());
    }

    @PostMapping("/find")
    public ResponseEntity<?> findFileByPath(@RequestBody String filepath) { // <-- Must be @RequestBody

        Optional<FileMetaData.FileMetadata> fileOpt = fileRepository.findByFilePath(filepath.trim());

        if (fileOpt.isEmpty()) {
            return new ResponseEntity<>("File not found in metadata", HttpStatus.NOT_FOUND);
        }
        return ResponseEntity.ok(fileOpt.get());
    }
}