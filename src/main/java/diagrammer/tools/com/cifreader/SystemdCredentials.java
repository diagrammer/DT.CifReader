/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader;

/**
 *
 * @author supershaun
 */
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class SystemdCredentials {

    private SystemdCredentials() {
    }

    public static String read(String credentialName) {
        String directory = CIFReaderConfig.getRequiredEnv("CREDENTIALS_DIRECTORY");

        if (directory == null || directory.isBlank()) {
            throw new IllegalStateException(
                    "CREDENTIALS_DIRECTORY is not configured");
        }

        Path credentialPath = Path.of(directory)
                .resolve(credentialName);

        try {
            return Files.readString(credentialPath).stripTrailing();
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Unable to read credential: " + credentialName, ex);
        }
    }
}
