/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.pipeline;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import diagrammer.tools.com.cifreader.CIFReaderConfig;
import diagrammer.tools.com.cifreader.DTCifReaderMode;
import diagrammer.tools.com.cifreader.ProducerConsumerConfig;
import diagrammer.tools.com.cifreader.audit.ImportAuditRepository;
import diagrammer.tools.com.cifreader.audit.PostgresAuditRepo;
import diagrammer.tools.com.cifreader.cifrecord.fileheader.FileHeaderParser;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 *
 * @author supershaun
 */
public class DirectoryScannerUpdatedReadHDPC {

    private final FileHeaderParser hdParser;

    public DirectoryScannerUpdatedReadHDPC() {
        this.hdParser = new FileHeaderParser();
    }

    public List<UpdateImporter> run() {

        // Set up database config
        HikariConfig config = new HikariConfig();

        config.setJdbcUrl(CIFReaderConfig.get("datasource.url"));
        config.setUsername(CIFReaderConfig.get("datasource.user"));
        config.setPassword(CIFReaderConfig.get("datasource.password"));

        HikariDataSource ds = new HikariDataSource(config);
        JdbcTemplate jdbcTemplate = new JdbcTemplate(ds);
        ImportAuditRepository repo = new PostgresAuditRepo(jdbcTemplate);

        final DTCifReaderMode MODE = DTCifReaderMode.valueOf(CIFReaderConfig.get("dt.cifreader.run.mode"));
        final String TARGET_PATH = CIFReaderConfig.get("dt.cifreader.ciffile.target.path");
        final Path UPDATEFILE_INPUT_PATH = Path.of(TARGET_PATH, CIFReaderConfig.get("dt.cifreader.ciffile.update.path.input"));
        final Path UPDATEFILE_OUTPUT_PATH = Path.of(TARGET_PATH, CIFReaderConfig.get("dt.cifreader.ciffile.update.path.output"));
        final int MAX_FILES = Integer.parseInt(CIFReaderConfig.get("dt.cifreader.maxfiles"));

        // Make sure the files actually exist!
        File[] files = new File(UPDATEFILE_INPUT_PATH.toString()).listFiles();

        if (files == null) {
            System.getLogger(DirectoryScannerUpdatedReadHDPC.class.getName()).log(System.Logger.Level.INFO, "No files found on path {0}. Finsihing up.", UPDATEFILE_INPUT_PATH);
            return List.of();
        }

        // Get our list of paths, read the HD line and the extract date      
        Map<LocalDate, UpdateFile> updateFiles = Stream.
                of(
                        new File(UPDATEFILE_INPUT_PATH.toString()).listFiles()
                ).
                filter(
                        (file) -> file.isFile()
                ).
                map(
                        (file) -> readHDLine(file)
                ).
                limit(
                        MAX_FILES
                ).
                collect(
                        Collectors.toMap(
                                (hdFileRecord) -> hdFileRecord.hdRecord().getExtractDateAsLocalDate(),
                                (hdFileRecord) -> new UpdateFile(hdFileRecord.file().getName(), hdFileRecord.file().toPath(), FileHash.sha256(hdFileRecord.file().toPath())),
                                (existing, replacement) -> {
                                    throw new IllegalStateException("Duplicate extract date");
                                },
                                TreeMap::new)
                );

        // Check for hashes in DB
        List<UpdateFile> jobsToMake = updateFiles.
                values().
                stream().
                filter(
                        (updateFile) -> !repo.hashExists(updateFile.hash())
                ).
                toList();

        // Create a directory for each of these
        jobsToMake.forEach(updateFile -> {
            try {
                Files.createDirectories(Path.of(UPDATEFILE_OUTPUT_PATH.toString(), updateFile.fileName() + ".update"));
            } catch (IOException e) {
                throw new RuntimeException("Failed to create output directory for " + updateFile.fileName(), e);
            }
        });

        List<UpdateImporter> pc = jobsToMake.
                stream().
                map(
                        (updateFile) -> new ProducerConsumerConfig(
                                Path.of(UPDATEFILE_INPUT_PATH.toString(), updateFile.fileName()).toString(),
                                Path.of(UPDATEFILE_OUTPUT_PATH.toString(), updateFile.fileName() + ".update/").toString(),
                                MODE,
                                updateFile.fileName(),
                                updateFile.hash())
                ).
                map(
                        (pcConfig) -> new UpdateImporter(pcConfig, repo)
                ).
                toList();

        return pc;
    }

    private FileHeaderRecordWithFile readHDLine(File filePath) {

        String header = "";

        try (BufferedReader reader = Files.newBufferedReader(filePath.toPath())) {
            header = reader.readLine();
        } catch (IOException ex) {
            System.getLogger(DirectoryScannerUpdatedReadHDPC.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        }

        return new FileHeaderRecordWithFile(hdParser.parse(header), filePath);
    }
}
