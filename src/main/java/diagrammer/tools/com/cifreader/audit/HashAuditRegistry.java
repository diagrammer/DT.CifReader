/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.audit;

import diagrammer.tools.com.cifreader.CIFReaderConfig;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 *
 * @author supershaun
 */
public class HashAuditRegistry {

    private final Set<String> knownHashes;
    
    private final Path hashPath;

    private final Object fileLock;

    public HashAuditRegistry() {
        String pathString = CIFReaderConfig.get("dt.cifreader.audit.path");
        String hashFileString = CIFReaderConfig.get("dt.cifreader.audit.hashes");
        
        this.hashPath = Path.of(pathString, hashFileString);
        this.knownHashes = ConcurrentHashMap.newKeySet();
        this.fileLock = new Object();

        setUpHashes();
        loadHashes();
    }

    public boolean registerSuccessfulHash(HashAuditEntry entry) {
        if (!knownHashes.add(entry.hash())) {
            return false;
        }

        try {
            appendToFile(entry);
            return true;
        } catch (RuntimeException ex) {
            knownHashes.remove(entry.hash());
            throw ex;
        }
    }
    
    public boolean hashExists(String hashString) {
        return knownHashes.contains(hashString);
    }

    private void setUpHashes() {
        try {
            Path parent = hashPath.getParent();
            
            if (parent != null) {
                Files.createDirectories(parent);
            }

            if (!Files.exists(hashPath)) {
                Files.createFile(hashPath);
            }
        } catch (IOException ex) {
            throw new RuntimeException("Failed to set up hash audit file: " + hashPath, ex);
        }
    }

    private void loadHashes() {

        try {
            for (String line : Files.readAllLines(hashPath, StandardCharsets.UTF_8)) {
                if (!line.isBlank()) {
                    String[] parts = line.split(",");
                    knownHashes.add(parts[0]);
                }
            }
        } catch (IOException ex) {
            throw new RuntimeException("Failed to load hash audit file: " + hashPath, ex);
        }
    }

    private void appendToFile(HashAuditEntry entry) {
        synchronized (fileLock) {
            try (BufferedWriter writer
                    = Files.newBufferedWriter(
                            hashPath,
                            StandardCharsets.UTF_8,
                            StandardOpenOption.CREATE,
                            StandardOpenOption.APPEND)) {

                writer.write(entry.hash() + ","
                        + entry.fileName() + ","
                        + entry.importedAt());

                writer.newLine();

            } catch (IOException ex) {
                throw new RuntimeException("Failed to append hash audit entry to: " + hashPath, ex);
            }
        }
    }
}
