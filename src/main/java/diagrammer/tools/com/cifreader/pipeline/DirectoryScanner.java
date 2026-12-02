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
import java.util.stream.Stream;

/**
 *
 * @author supershaun
 */
public class DirectoryScanner {

    private final FileHeaderParser hdParser;
    private final CifRepository repo;

    public DirectoryScanner(CifRepository repo) {
        this.hdParser = new FileHeaderParser();
        this.repo = repo;
    }

    public List<CIFImporter> run(CifFileType cifFileType) {
        
        final String TARGET_PATH = CIFReaderConfig.getRequiredEnv("DT_CIF_ROOT");
        final Path CIF_INPUT_PATH = Path.of(TARGET_PATH, CIFReaderConfig.get("dt.cifreader.ciffile.update.path.input"));
        final Path CIF_OUTPUT_PATH = Path.of(TARGET_PATH, CIFReaderConfig.get("dt.cifreader.ciffile.update.path.output"));
        final int MAX_FILES = Integer.parseInt(CIFReaderConfig.get("dt.cifreader.maxfiles"));

        // Make sure the files actually exist!
        File[] files = new File(CIF_INPUT_PATH.toString()).listFiles();

        if (files == null) {
            System.getLogger(DirectoryScanner.class.getName()).log(System.Logger.Level.INFO, "No files found on path {0}. Finsihing up.", CIF_INPUT_PATH);
            return List.of();
        }

        final LocalDate fullBaseline = cifFileType == CifFileType.UPDATE
                ? repo.getLastFullDate()
                        .orElseThrow(() -> new IllegalStateException(
                                "No successful FULL import found"))
                : null;

        List<ProducerConsumerConfig> configs = Stream.of(files)
                .filter(File::isFile)
                .map(this::readHDLine)
                .filter(record -> cifFileType.getIndicator()
                        .equals(record.hdRecord().UPDATE_IND()))
                .filter(record -> fullBaseline == null
                        || record.hdRecord()
                                .getExtractDateAsLocalDate()
                                .isAfter(fullBaseline))
                .sorted(Comparator.comparing(
                        t -> t.hdRecord().getLocalDateTime()))
                .map(record -> new ProducerConsumerConfig(
                        record.file().toPath().toString(),
                        record.getProcessingDirectory(CIF_OUTPUT_PATH),
                        record.getCompletedDirectory(CIF_OUTPUT_PATH),
                        cifFileType,
                        record.file().getName(),
                        FileHash.sha256(record.file().toPath()),
                        record.hdRecord().getLocalDateTime()
                ))
                .filter(config -> repo.requiresParsing(config.fileHash()))
                .toList();

        if ("U".equals(cifFileType.getIndicator())) {
            validateUpdateSequence(configs);
        }

        return configs.stream()
                .limit(MAX_FILES)
                .map(config -> new CIFImporter(config, repo))
                .toList();
    }

    private FileHeaderRecordWithFile readHDLine(File filePath) {

        String header = "";

        try (BufferedReader reader = Files.newBufferedReader(filePath.toPath())) {
            header = reader.readLine();
        } catch (IOException ex) {
            System.getLogger(DirectoryScanner.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        }

        return new FileHeaderRecordWithFile(hdParser.parse(header), filePath);
    }

    private void validateUpdateSequence(
            List<ProducerConsumerConfig> configs) {

        if (configs.isEmpty()) {
            return;
        }

        LocalDate expectedDate = repo.getLastParsedDate()
                .orElseThrow(() -> new IllegalStateException(
                        "No successful FULL import found"))
                .plusDays(1);

        for (ProducerConsumerConfig config : configs) {

            LocalDate actualDate = config.extractDateTime()
                    .toLocalDate();

            if (!expectedDate.equals(actualDate)) {
                throw new IllegalStateException(
                        "Invalid CIF update sequence. Expected "
                        + expectedDate
                        + " but found "
                        + actualDate
                        + " in file "
                        + config.inputPath());
            }

            expectedDate = expectedDate.plusDays(1);
        }
    }
}
