package com.example.StorageTieringProject;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface FileMetadataRepository extends JpaRepository<FileMetaData.FileMetadata, Long> {

    Optional<FileMetaData.FileMetadata> findByFilePath(String filePath);    // We will add custom query methods here later if we need them.
    // For now, JpaRepository gives us:
    // - save()
    // - findById()
    // - findAll()
    // - delete()
    // ...and much more, for free.
}
