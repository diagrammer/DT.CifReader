/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.pipeline;

import diagrammer.tools.com.cifreader.CIFReaderConfig;
import diagrammer.tools.com.cifreader.CifFileType;
import diagrammer.tools.com.cifreader.ProducerConsumerConfig;
import diagrammer.tools.com.cifreader.audit.CifRepository;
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

/**
 *
 * @author supershaun
 */
public class DirectoryScannerUpdatedReadHDPC {

    private final FileHeaderParser hdParser;
    private final CifRepository repo;

    public DirectoryScannerUpdatedReadHDPC(CifRepository repo) {
        this.hdParser = new FileHeaderParser();
        this.repo = repo;
    }

    public List<CIFImporter> run(CifFileType cifFileType) {

        //final DTCifReaderMode MODE = DTCifReaderMode.valueOf(CIFReaderConfig.get("dt.cifreader.run.mode"));
        final String TARGET_PATH = CIFReaderConfig.getRequiredEnv("DT_CIF_ROOT");
        final Path CIF_INPUT_PATH = Path.of(TARGET_PATH, CIFReaderConfig.get("dt.cifreader.ciffile.update.path.input"));
        final Path CIF_OUTPUT_PATH = Path.of(TARGET_PATH, CIFReaderConfig.get("dt.cifreader.ciffile.update.path.output"));
        final int MAX_FILES = Integer.parseInt(CIFReaderConfig.get("dt.cifreader.maxfiles"));

       // Make sure the files actually exist!
        File[] files = new File(CIF_INPUT_PATH.toString()).listFiles();

        if (files == null) {
            System.getLogger(DirectoryScannerUpdatedReadHDPC.class.getName()).log(System.Logger.Level.INFO, "No files found on path {0}. Finsihing up.", CIF_INPUT_PATH);
            return List.of();
        }

        // Get our list of paths, read the HD line and the extract date      
        Map<LocalDate, CifFile> cifFiles = Stream.
                of(
                        files
                ).
                filter(
                        (file) -> file.isFile()
                ).
                map(
                        (file) -> readHDLine(file)
                ).
                filter(
                        (record) -> cifFileType.getIndicator().equals(record.hdRecord().UPDATE_IND())
                ).
                collect(
                        Collectors.toMap(
                                record -> record.hdRecord()
                                        .getExtractDateAsLocalDate(),
                                record -> new CifFile(
                                        record.file().getName(),
                                        record.file().toPath(),
                                        FileHash.sha256(record.file().toPath())
                                ),
                                (existing, replacement) -> {
                                    throw new IllegalStateException(
                                            "Duplicate extract date");
                                },
                                TreeMap::new)
                );

        // Check for hashes in DB
        List<CifFile> jobsToMake = cifFiles.
                values().
                stream().
                limit(MAX_FILES).
                filter(
                        (updateFile) -> !repo.hashExists(updateFile.hash())
                ).
                toList();

        // Create a directory for each of these
        /* THIS IS MOVING TO CIFImport
        jobsToMake.forEach(updateFile -> {
            try {
                Files.createDirectories(Path.of(CIF_OUTPUT_PATH.toString(), updateFile.fileName() + ".parsed"));
            } catch (IOException e) {
                throw new RuntimeException("Failed to create output directory for " + updateFile.fileName(), e);
            }
        });*/

        List<CIFImporter> pc = jobsToMake.
                stream().
                map(
                        (updateFile) -> new ProducerConsumerConfig(
                                Path.of(CIF_INPUT_PATH.toString(), updateFile.fileName()).toString(),
                                Path.of(CIF_OUTPUT_PATH.toString(), updateFile.fileName() + ".parsed/").toString(),
                                cifFileType,
                                updateFile.fileName(),
                                updateFile.hash())
                ).
                map(
                        (pcConfig) -> new CIFImporter(pcConfig, repo)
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
