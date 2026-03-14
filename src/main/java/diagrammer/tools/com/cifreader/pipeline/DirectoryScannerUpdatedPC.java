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
import diagrammer.tools.com.cifreader.audit.HashAuditRegistry;
import diagrammer.tools.com.cifreader.audit.ImportAuditRepository;
import diagrammer.tools.com.cifreader.audit.PostgresAuditRepo;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 *
 * @author supershaun
 */
public class DirectoryScannerUpdatedPC {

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
        final String FULLFILE_PATH = TARGET_PATH + CIFReaderConfig.get("dt.cifreader.ciffile.full.path");
        final String UPDATEFILE_PATH = TARGET_PATH + CIFReaderConfig.get("dt.cifreader.ciffile.update.path");
        final int MAX_FILES = Integer.parseInt(CIFReaderConfig.get("dt.cifreader.maxfiles"));
        final HashAuditRegistry registry = new HashAuditRegistry();

        // Make sure the files actually exist!
        File[] files = new File(UPDATEFILE_PATH).listFiles();

        if (files == null) {
            System.getLogger(DirectoryScannerUpdatedPC.class.getName()).log(System.Logger.Level.INFO, "No files found on path {0}. Finsihing up.", UPDATEFILE_PATH);
            return List.of();
        }

        // Get our list of paths        
        List<UpdateFile> updateFiles = Stream.
                of(
                        new File(UPDATEFILE_PATH).listFiles()
                ).
                filter(
                        (file) -> file.isFile()
                ).
                sorted(
                        Comparator.comparing(File::getName)
                ).
                filter(
                        (updateFile) -> updateFile.getName().matches("^\\d{8}_\\d{4}-Update(?:Mon|Tue|Wed|Thu|Fri|Sat|Sun)CIF$")
                ).
                limit(
                        MAX_FILES
                ).
                map(
                        (file) -> new UpdateFile(file.getName(), file.toPath(), FileHash.sha256(file.toPath()))
                ).
                toList();

        // Check for hashes in DB
        List<UpdateFile> jobsToMake = updateFiles.
                stream().
                filter(
                        (updateFile) -> !repo.hashExists(updateFile.hash())
                ).
                toList();

        // Create a directory for each of these
        jobsToMake.forEach(updateFile -> {
            try {
                Files.createDirectories(Path.of(UPDATEFILE_PATH, updateFile.fileName() + ".update"));
            } catch (IOException e) {
                throw new RuntimeException("Failed to create output directory for " + updateFile.fileName(), e);
            }
        });

        List<UpdateImporter> pc = jobsToMake.
                stream().
                map(
                        (updateFile) -> new ProducerConsumerConfig(
                                Path.of(UPDATEFILE_PATH, updateFile.fileName()).toString(),
                                Path.of(UPDATEFILE_PATH, updateFile.fileName() + ".update").toString(),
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
}
