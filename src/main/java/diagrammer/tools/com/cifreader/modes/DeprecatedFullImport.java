/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.modes;

import diagrammer.tools.com.cifreader.CIFReaderConfig;
import diagrammer.tools.com.cifreader.DTCifReader;
import diagrammer.tools.com.cifreader.CifFileType;
import diagrammer.tools.com.cifreader.ProducerConsumerConfig;
import diagrammer.tools.com.cifreader.audit.CifRepository;
import diagrammer.tools.com.cifreader.pipeline.DirectoryScannerUpdatedPC;
import diagrammer.tools.com.cifreader.pipeline.FileHash;
import diagrammer.tools.com.cifreader.pipeline.FullCIFImporter;
import java.io.File;
import java.nio.file.Path;

/**
 *
 * @author supershaun
 */
public class DeprecatedFullImport implements RunningMode {

    private final CifRepository repo;

    public DeprecatedFullImport(CifRepository repo) {
        this.repo = repo;
    }
    
    @Override
    public void run() {
        final String TARGET_PATH = CIFReaderConfig.getRequiredEnv("DT_CIF_ROOT");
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

                // Check for hashes in DB
                Boolean alreadySeen = repo.hashExists(hash);

                if (!alreadySeen) {
                    FullCIFImporter importer = new FullCIFImporter(new ProducerConsumerConfig(files[0].toString(),
                            FULL_PATH.toString(),
                            CifFileType.FULL,
                            files[0].getName(),
                            hash),
                            repo);

                    importer.run();
                } else {
                    System.getLogger(DTCifReader.class.getName())
                            .log(System.Logger.Level.INFO,
                                    "This file {0} has already been parsed. Skipping.", files[0].getName());
                    return;
                }
    }
    
}
