# Smart Storage Tiering System

This project is a complete client-server application that automatically manages file storage tiers (SSD, HDD, Cloud) based on user-set priority and file access frequency.

It consists of two applications:
1.  **The Server:** A Spring Boot backend that manages all file metadata, API logic, and the automated tiering scheduler.
2.  **The Client:** A JavaFX desktop agent that watches the user's folders for new files and file access, and then reports back to the server.

---

## Tech Stack

* **Backend (Server):** Java, Spring Boot, Spring Data JPA, RESTful APIs
* **Database:** PostgreSQL
* **Client (Agent):** Java, JavaFX, `java.nio.WatchService`
* **Build:** Maven

---

## How to Run

You must run both applications simultaneously.

### 1. The Server (Spring Boot)

1.  **Database:** Start PostgreSQL and create a new, empty database (e.g., `storage_tiering_db`).
2.  **Configure:** Open `/StorageTieringProject/src/main/resources/application.properties`.
3.  Update the `spring.datasource.username` and `spring.datasource.password` to match your database.
4.  **Run:** Open the `StorageTieringProject` in an IDE and run the `StorageTieringProjectApplication.java` file.
    * *Note: The scheduler is set to run weekly by default. To test it, change the `@Scheduled` annotation in `TieringScheduler.java` to `@Scheduled(fixedRate = 60000)`.*

### 2. The Client (JavaFX Agent)

1.  **Configure:** Open `/StorageTieringAgent/src/main/java/org/example/FileWatcher.java`.
2.  Update the `FOLDER_TO_WATCH`, `SSD_PATH`, `HDD_PATH`, and `CLOUD_PATH` constants to match your folder structure.
3.  **Run:** Open the `StorageTieringAgent` project in an IDE. In the **Maven** panel, run the `javafx:run` command.

---

## How to Use

1.  **Add a New File:** Drag and drop any file into your `WatchZone` folder. A pop-up will appear (one at a time) to set its priority. The file will then be moved to the correct tier.
2.  **Log an "Access":** Open any file in your `storage/ssd`, `storage/hdd`, or `storage/cloud` folders, make a change, and press **Save (Ctrl+S)**. The agent will log the access.


# Smart Storage Tiering System

**Watch the Project Demo Video Here:** [https://drive.google.com/file/d/1satsCI2AH2Uv54ALhm6fvhG72ffm77RU/view?usp=sharing]

This project is a complete client-server application...
