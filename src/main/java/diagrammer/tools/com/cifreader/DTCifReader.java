/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */
package diagrammer.tools.com.cifreader;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import diagrammer.tools.com.cifreader.audit.ImportAuditRepository;
import diagrammer.tools.com.cifreader.audit.PostgresAuditRepo;
import diagrammer.tools.com.cifreader.pipeline.DirectoryScannerUpdatedReadHDPC;
import diagrammer.tools.com.cifreader.pipeline.DirectoryScannerUpdatedPC;
import diagrammer.tools.com.cifreader.pipeline.FileHash;
import diagrammer.tools.com.cifreader.pipeline.FullCIFImporter;
import diagrammer.tools.com.cifreader.pipeline.RebuildAuditsTask;
import diagrammer.tools.com.cifreader.pipeline.UpdateImporter;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.springframework.jdbc.core.JdbcTemplate;

public class DTCifReader {

    public static void main(String[] args) {
        String RUN_MODE = CIFReaderConfig.get("dt.cifreader.run.mode");

        switch (RUN_MODE) {
            case ("FULL") -> {
                // Set up database config
                HikariConfig config = new HikariConfig();

                config.setJdbcUrl(CIFReaderConfig.get("datasource.url"));
                config.setUsername(CIFReaderConfig.get("datasource.user"));
                config.setPassword(CIFReaderConfig.get("datasource.password"));

                HikariDataSource ds = new HikariDataSource(config);
                JdbcTemplate jdbcTemplate = new JdbcTemplate(ds);
                ImportAuditRepository repo = new PostgresAuditRepo(jdbcTemplate);

                final String TARGET_PATH = CIFReaderConfig.get("dt.cifreader.ciffile.target.path");
                final String FULL_IMPORT_PATH = CIFReaderConfig.get("dt.cifreader.ciffile.full.path");
                
                final Path FULL_PATH = Path.of(TARGET_PATH, FULL_IMPORT_PATH);

                File[] files = new File(FULL_PATH.toString()).listFiles();

                if (files == null) {
                    System.getLogger(DirectoryScannerUpdatedPC.class.getName()).log(System.Logger.Level.INFO, "No files found on path {0}. Finsihing up.", FULL_PATH);
                    return;
                }

                if (files.length != 1) {
                    System.getLogger(DTCifReader.class.getName()).log(System.Logger.Level.ERROR, "Incorrect number of files found. Needed 1 but found {0} ", files.length);
                }

                String hash = FileHash.sha256(files[0].toPath());

                FullCIFImporter importer = new FullCIFImporter(new ProducerConsumerConfig(files[0].toString(),
                        FULL_PATH.toString(),
                        DTCifReaderMode.FULL,
                        "full-import",
                        hash),
                        repo);
                
                importer.run();
            }

            case ("UPDATE") -> {
                DirectoryScannerUpdatedReadHDPC directoryScanner = new DirectoryScannerUpdatedReadHDPC();

                List<UpdateImporter> jobs = directoryScanner.run();

                ExecutorService es = Executors.newFixedThreadPool(2);

                for (Runnable pc : jobs) {
                    es.submit(pc);
                }

                es.shutdown();

                try {
                    es.awaitTermination(2, TimeUnit.MINUTES);
                } catch (InterruptedException ex) {
                    System.getLogger(DTCifReader.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
                    Thread.currentThread().interrupt();
                }
            }
            case ("REBUILD_AUDIT") -> {
                RebuildAuditsTask rat = new RebuildAuditsTask();
            try {
                rat.rebuildAuditFromReports();
            } catch (IOException ex) {
                System.getLogger(DTCifReader.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
            }
            }
            case ("TEST") -> {
                DirectoryScannerUpdatedReadHDPC newPC = new DirectoryScannerUpdatedReadHDPC();
                
                newPC.run();
            }

        }

// Full Import
        //FullImportProducerConsumer fipc = new FullImportProducerConsumer();
        //fipc.run();
        // Updates
    }
}
