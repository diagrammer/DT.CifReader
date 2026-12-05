/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.modes;

import diagrammer.tools.com.cifreader.CIFReaderConfig;
import diagrammer.tools.com.cifreader.CifFileType;
import diagrammer.tools.com.cifreader.audit.CifRepository;
import diagrammer.tools.com.config.DTCoreConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Comparator;

/**
 *
 * @author supershaun
 */
public class CleanMode implements RunningMode {

    private final CifRepository repository;

    public CleanMode(CifRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run() {
         // Setup Paths         
        final String FULL_DIR = CIFReaderConfig.get("dt.cifreader.ciffile.full.path");
        final String UPDATE_DIR = CIFReaderConfig.get("dt.cifreader.ciffile.update.path");

        final Path cifRoot = Path.of(
                CIFReaderConfig.getRequiredEnv("DT_CIF_ROOT"));

        final Path CIF_OUTPUT_PATH = cifRoot
                .resolve(CIFReaderConfig.get("dt.cifreader.ciffile.output.path"));
        
        try {
            repository.clean();
            
            emptyDirectory(CIF_OUTPUT_PATH.resolve(FULL_DIR));
            emptyDirectory(CIF_OUTPUT_PATH.resolve(UPDATE_DIR));
        } catch (SQLException ex) {
            System.getLogger(CleanMode.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        } catch (IOException ex) {
            System.getLogger(CleanMode.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        }
    }

    private void emptyDirectory(Path directory) throws IOException {
        if (!Files.isDirectory(directory)) {
            throw new IOException("Directory does not exist: " + directory);
        }

        try (var paths = Files.walk(directory)) {
            for (Path path : paths
                    .sorted(Comparator.reverseOrder())
                    .filter(p -> !p.equals(directory))
                    .toList()) {

                Files.delete(path);
            }
        }
    }
}
