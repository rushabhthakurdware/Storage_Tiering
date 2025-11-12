package com.example.StorageTieringProject;


import com.example.StorageTieringProject.FileMetaData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

@Service
public class TieringScheduler {

    @Autowired
    private FileMetadataRepository fileRepository;

    @Autowired
    private FileService fileService;

    @Scheduled(cron = "0 0 0 * * MON")
    public void runTieringLogic() {
        System.out.println("--- Running Tiering Logic Check ---");

        List<FileMetaData.FileMetadata> allFiles = fileRepository.findAll();

        for (FileMetaData.FileMetadata file : allFiles) {
            try {
                processFile(file);
            } catch (IOException e) {
                System.err.println("Failed to process file " + file.getFileName() + ": " + e.getMessage());
            }
        }
        System.out.println("--- Tiering Logic Complete ---");
    }

    private void processFile(FileMetaData.FileMetadata file) throws IOException {

        if (file.getPriority() == Priority.HIGH) {
            if (file.getCurrentTier() != Tier.SSD) {
                System.out.println("PROMOTING (High-Priority): " + file.getFileName() + " to SSD");
                fileService.moveFile(file, Tier.SSD);
            }
            resetCounter(file);
            return;
        }

        int accessCount = file.getAccessCountSinceLastCheck();
        Tier currentTier = file.getCurrentTier();

        if (currentTier == Tier.CLOUD && accessCount > 20) {
            System.out.println("PROMOTING (Freq): " + file.getFileName() + " to HDD");
            fileService.moveFile(file, Tier.HDD);

        } else if (currentTier == Tier.HDD && accessCount > 30) {
            System.out.println("PROMOTING (Freq): " + file.getFileName() + " to SSD");
            fileService.moveFile(file, Tier.SSD);
        }

        else if (currentTier == Tier.SSD && accessCount < 50) {
            System.out.println("DEMOTING (Freq): " + file.getFileName() + " to HDD");
            fileService.moveFile(file, Tier.HDD);

        } else if (currentTier == Tier.HDD && accessCount < 20) {
            System.out.println("DEMOTING (Freq): " + file.getFileName() + " to CLOUD");
            fileService.moveFile(file, Tier.CLOUD);
        }

        resetCounter(file);
    }

    private void resetCounter(FileMetaData.FileMetadata file) {
        file.setAccessCountSinceLastCheck(0);
        file.setLastChecked(Instant.now());
        fileRepository.save(file);
    }
}