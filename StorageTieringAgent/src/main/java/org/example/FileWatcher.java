package org.example;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.*;
import java.util.Optional;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class FileWatcher extends Application {

    private static final String FOLDER_TO_WATCH = "C:/JavaStorageTest/WatchZone";
    private static final String SERVER_API_URL = "http://localhost:8081/api/files";

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    private final Queue<Path> fileQueue = new ConcurrentLinkedQueue<>();
    private final AtomicBoolean isProcessing = new AtomicBoolean(false);

        private final java.util.Set<String> filesBeingAccessed =
            java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    @Override
    public void start(Stage primaryStage) {
        System.out.println("Starting Desktop Agent...");
        startFileWatcher();
        Platform.setImplicitExit(false);
    }


    private static final String SSD_PATH = "C:/JavaStorageTest/storage/ssd";
    private static final String HDD_PATH = "C:/JavaStorageTest/storage/hdd";
    private static final String CLOUD_PATH = "C:/JavaStorageTest/storage/cloud"; // <-- ADD THIS LINE


    private void startFileWatcher() {
        executorService.submit(() -> {
            try (WatchService watchService = FileSystems.getDefault().newWatchService()) {
                Path watchZoneDir = Paths.get(FOLDER_TO_WATCH);
                watchZoneDir.register(watchService, StandardWatchEventKinds.ENTRY_CREATE);
                System.out.println("Watching for NEW files in: " + FOLDER_TO_WATCH);

                Path ssdDir = Paths.get(SSD_PATH);
                ssdDir.register(watchService, StandardWatchEventKinds.ENTRY_MODIFY);
                System.out.println("Watching for ACCESS (modify) in: " + SSD_PATH);

                Path hddDir = Paths.get(HDD_PATH);
                hddDir.register(watchService, StandardWatchEventKinds.ENTRY_MODIFY);
                System.out.println("Watching for ACCESS (modify) in: " + HDD_PATH);

                // --- THIS IS THE NEW PART ---
                Path cloudDir = Paths.get(CLOUD_PATH);
                cloudDir.register(watchService, StandardWatchEventKinds.ENTRY_MODIFY);
                System.out.println("Watching for ACCESS (modify) in: " + CLOUD_PATH);
                // --- END OF NEW PART ---

                while (true) {
                    WatchKey key;
                    try {
                        key = watchService.take();
                    } catch (InterruptedException e) {
                        System.err.println("Watch service interrupted.");
                        return;
                    }

                    TimeUnit.MILLISECONDS.sleep(500);

                    for (WatchEvent<?> event : key.pollEvents()) {
                        WatchEvent<Path> ev = (WatchEvent<Path>) event;
                        Path newFileName = ev.context();
                        Path dir = (Path) key.watchable();
                        Path fullFilePath = dir.resolve(newFileName);

                        if (event.kind() == StandardWatchEventKinds.ENTRY_CREATE) {
                            System.out.println("---");
                            System.out.println("QUEUED (Create): " + newFileName);
                            fileQueue.add(fullFilePath);
                            Platform.runLater(this::processQueue);

                        } else if (event.kind() == StandardWatchEventKinds.ENTRY_MODIFY) {
                            if (filesBeingAccessed.contains(fullFilePath.toString())) {
                                continue;
                            }
                            filesBeingAccessed.add(fullFilePath.toString());

                            System.out.println("---");
                            System.out.println("DETECTED (Access): " + newFileName);
                            Platform.runLater(() -> handleFileAccess(fullFilePath));
                        }
                    }
                    key.reset();
                }
            } catch (IOException | InterruptedException e) {
                System.err.println("Error: " + e.getMessage());
            }
        });
    }
    private void processQueue() {
        if (!isProcessing.compareAndSet(false, true)) {
            return;
        }

        Path filePath = fileQueue.poll();

        if (filePath == null) {
            isProcessing.set(false);
            return;
        }

        handleNewFile(filePath);
    }

    private void handleNewFile(Path filePath) {
        System.out.println("Handling file: " + filePath.toString());
        String priority = null;

        try {
            priority = askForPriority(filePath.getFileName().toString());

            if (priority != null) {
                System.out.println("User selected: " + priority);

                final String finalPriority = priority;
                new Thread(() -> {
                    try {
                        System.out.println("--- API call started ---");
                        callIngestApi(filePath, finalPriority);
                    } catch (Throwable t) {
                        System.err.println("--- FATAL ERROR IN BACKGROUND THREAD ---");
                        t.printStackTrace();
                    }
                }).start();

            } else {
                System.out.println("User cancelled. File will be ignored.");
            }
        } finally {
            isProcessing.set(false);
            Platform.runLater(this::processQueue);
        }
    }

    private void callIngestApi(Path filePath, String priority) {
        System.out.println("--- DEBUG: Inside callIngestApi method ---");
        try {
            System.out.println("Uploading file " + filePath.getFileName() + " with priority " + priority);
            String boundary = "Boundary-" + UUID.randomUUID().toString();
            System.out.println("--- DEBUG: Building multipart body... ---");
            byte[] body = buildMultipartBody(filePath, priority, boundary);
            System.out.println("--- DEBUG: Building request for " + SERVER_API_URL + "/ingest ---");
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(SERVER_API_URL + "/ingest"))
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                    .build();
            System.out.println("--- DEBUG: Sending request to server... ---");
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            System.out.println("--- DEBUG: Got response code: " + response.statusCode());
            if (response.statusCode() == 201) {
                System.out.println("SUCCESS: File uploaded. Server response: " + response.body());
            } else {
                System.err.println("ERROR: Upload failed. Status: " + response.statusCode() + ", Body: " + response.body());
            }
        } catch (Exception e) {
            System.err.println("--- DEBUG: !!! EXCEPTION CAUGHT !!! ---");
            System.err.println("Exception during API call: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private String askForPriority(String fileName) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("New File Detected");
        alert.setHeaderText("Set priority for: " + fileName);
        alert.setContentText("Please choose the priority for this file:");
        ButtonType buttonHigh = new ButtonType("High");
        ButtonType buttonModerate = new ButtonType("Moderate");
        ButtonType buttonLow = new ButtonType("Low");
        ButtonType buttonCancel = new ButtonType("Cancel", ButtonType.CANCEL.getButtonData());
        alert.getButtonTypes().setAll(buttonHigh, buttonModerate, buttonLow, buttonCancel);
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent()) {
            if (result.get() == buttonHigh) {
                return "HIGH";
            } else if (result.get() == buttonModerate) {
                return "MODERATE";
            } else if (result.get() == buttonLow) {
                return "LOW";
            }
        }
        return null;
    }

    private byte[] buildMultipartBody(Path filePath, String priority, String boundary) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        String lineFeed = "\r\n";
        String boundaryLine = "--" + boundary + lineFeed;
        bos.write(boundaryLine.getBytes());
        bos.write(("Content-Disposition: form-data; name=\"priority\"" + lineFeed + lineFeed).getBytes());
        bos.write(priority.getBytes());
        bos.write(lineFeed.getBytes());
        bos.write(boundaryLine.getBytes());
        bos.write(("Content-Disposition: form-data; name=\"file\"; filename=\"" + filePath.getFileName() + "\"" + lineFeed).getBytes());
        bos.write(("Content-Type: application/octet-stream" + lineFeed + lineFeed).getBytes());
        bos.write(Files.readAllBytes(filePath));
        bos.write(lineFeed.getBytes());
        bos.write(("--" + boundary + "--" + lineFeed).getBytes());
        return bos.toByteArray();
    }

    private void handleFileAccess(Path filePath) {
        System.out.println("Handling access for: " + filePath.getFileName());

        new Thread(() -> {
            try {
                System.out.println("--- API: Finding file ID... ---");
                // This part stays the same: it finds the ID and calls the access API
                callFindApi(filePath);

            } catch (Throwable t) {
                System.err.println("--- FATAL ERROR in handleFileAccess thread ---");
                t.printStackTrace();
            } finally {

                try {

                    TimeUnit.SECONDS.sleep(5);
                } catch (InterruptedException e) {
                    // ignore
                }
                filesBeingAccessed.remove(filePath.toString());
                System.out.println("--- COOLDOWN complete for: " + filePath.getFileName());

            }
        }).start();
    }


    private void callFindApi(Path filePath) {
        try {
            // Convert the Windows path C:\... to C:/...
            String pathStr = filePath.toString().replace("\\", "/");

            System.out.println("--- DEBUG: Finding by path (POST): " + pathStr);


            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(SERVER_API_URL + "/find"))
                    .header("Content-Type", "text/plain") // Send as plain text
                    .POST(HttpRequest.BodyPublishers.ofString(pathStr)) // Put the path in the body
                    .build();
            // --- END OF FIX ---

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                System.out.println("--- API: Found file. Response: " + response.body());

                String responseBody = response.body();
                String idTag = "\"id\":";
                int idIndex = responseBody.indexOf(idTag);
                if (idIndex != -1) {
                    int idStartIndex = idIndex + idTag.length();
                    int idEndIndex = responseBody.indexOf(",", idStartIndex);
                    if(idEndIndex == -1) {
                        idEndIndex = responseBody.indexOf("}", idStartIndex);
                    }

                    String idStr = responseBody.substring(idStartIndex, idEndIndex);
                    long id = Long.parseLong(idStr);

                    callAccessApi(id, filePath.getFileName().toString());
                } else {
                    System.err.println("--- API ERROR: Could not parse ID from response ---");
                }
            } else {
                System.err.println("--- API ERROR: File not found in database. Status: " + response.statusCode());
                System.err.println("Response Body: " + response.body());
            }
        } catch (Exception e) {
            System.err.println("--- API ERROR (callFindApi): " + e.getMessage());
        }
    }

    private void callAccessApi(long id, String fileName) {
        try {
            String accessUrl = SERVER_API_URL + "/access/" + id;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(accessUrl))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                System.out.println("--- API SUCCESS: Access for " + fileName + " (ID: " + id + ") was recorded. ---");
                System.out.println("Server says: " + response.body());
            } else {
                System.err.println("--- API ERROR (callAccessApi): Failed to record access. Status: " + response.statusCode());
            }
        } catch (Exception e) {
            System.err.println("--- API ERROR (callAccessApi): " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}