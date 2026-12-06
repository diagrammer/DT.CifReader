/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.pipeline;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import diagrammer.tools.com.cifreader.CIFReaderConfig;
import diagrammer.tools.com.cifreader.audit.ImportAuditRecord;
import diagrammer.tools.com.cifreader.audit.CifRepository;
import diagrammer.tools.com.cifreader.modes.RunningMode;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.stream.Stream;

/**
 * Reads the audit.json files and adds them back into the database
 * @author supershaun
 */
public class RebuildAuditsMode implements RunningMode {

    final String TARGET_PATH = CIFReaderConfig.getRequiredEnv("DT_CIF_ROOT");
    final Path UPDATEFILE_PATH = Path.of(TARGET_PATH, CIFReaderConfig.get("dt.cifreader.ciffile.update.path.input"));
    
    private final CifRepository repo;

    public RebuildAuditsMode(CifRepository repo) {
        this.repo = repo;
    }

    @Override
    public void run() {        
        ObjectMapper mapper = new ObjectMapper();

        try (Stream<Path> paths = Files.list(UPDATEFILE_PATH)) {
            paths
                    .filter(Files::isDirectory)
                    .sorted()
                    .map(dir -> dir.resolve("import_report.json"))
                    .filter(path -> Files.exists(path) && Files.isRegularFile(path))
                    .map(path -> toImportAuditRecord(path, mapper))
                    .forEach(repo::recordImportReport);
        } catch (IOException ex) {
            System.getLogger(RebuildAuditsMode.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        }
    }

    private ImportAuditRecord toImportAuditRecord(Path reportPath, ObjectMapper mapper) {
        try {
            String rawJson = Files.readString(reportPath);
            JsonNode root = mapper.readTree(rawJson);
            JsonNode header = root.path("fileHeaderRecord");

            return new ImportAuditRecord(
                    0L,
                    root.path("filename").asText(),
                    root.path("hash").asText(),
                    Instant.now(),
                    root.path("numberStationEvents").asInt(),
                    root.path("newLocations").asInt(),
                    root.path("amendedLocations").asInt(),
                    root.path("deletedLocations").asInt(),
                    rawJson
            );
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to read import report: " + reportPath, ex);
        }
    }
}
