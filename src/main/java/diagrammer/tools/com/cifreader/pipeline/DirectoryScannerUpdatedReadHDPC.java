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
import java.util.Comparator;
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
        
        var jobsToMake = Stream.
                of(files).
                filter(
                        // Filter the files
                        (file) -> file.isFile()
                ).
                map(
                        // Read the HD line and parse into FileHeaderRecordWithFile
                        (file) -> readHDLine(file)
                ). 
                filter(
                        // Pick out the U or F (passed in as method argument)
                        (record) -> cifFileType.getIndicator().equals(record.hdRecord().UPDATE_IND())
                ). 
                sorted(
                        // Sort by extract date
                        Comparator.comparing((t) -> t.hdRecord().getExtractDateAsLocalDate())
                ).
                map(
                        // Make a CifFile object
                        (t) -> new CifFile(t.file().getName(), t.file().toPath(), FileHash.sha256(t.file().toPath()))
                ).
                filter(
                        // Pick out the files which need parsing
                        (updateFile) -> repo.requiresParsing(updateFile.hash())
                ).
                 map(
                         // Make up ProducerConsumerConfig objects
                        (updateFile) -> new ProducerConsumerConfig(
                                CIF_INPUT_PATH.resolve(updateFile.fileName()).toString(),
                                CIF_OUTPUT_PATH.resolve(updateFile.fileName() + ".parsed").toString(),
                                cifFileType,
                                updateFile.fileName(),
                                updateFile.hash())
                ).
                map(
                        // Create CIFImporterJob
                        (pcConfig) -> new CIFImporter(pcConfig, repo)
                ).
                toList();

        return jobsToMake;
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
