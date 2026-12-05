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
import diagrammer.tools.com.cifreader.modes.UpdateSequenceMode;
import diagrammer.tools.com.cifreader.reports.ImportReporter;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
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
    private final ImportReporter reporter;

    public DirectoryScanner(CifRepository repo, ImportReporter reporter) {
        this.hdParser = new FileHeaderParser();
        this.reporter = reporter;
        this.repo = repo;
    }

    public DirectoryScanResult run(CifFileType cifFileType) {

        // Setup Paths
        String cifTypeFolder = cifFileType == CifFileType.FULL
                ? CIFReaderConfig.get("dt.cifreader.ciffile.full.path")
                : CIFReaderConfig.get("dt.cifreader.ciffile.update.path");

        final Path cifRoot = Path.of(
                CIFReaderConfig.getRequiredEnv("DT_CIF_ROOT"));

        final Path CIF_INPUT_PATH = cifRoot
                .resolve(CIFReaderConfig.get("dt.cifreader.ciffile.input.path"))
                .resolve(cifTypeFolder);

        final Path CIF_OUTPUT_PATH = cifRoot
                .resolve(CIFReaderConfig.get("dt.cifreader.ciffile.output.path"))
                .resolve(cifTypeFolder);
        
        // Options
        final int MAX_FILES = Integer.parseInt(CIFReaderConfig.get("dt.cifreader.maxfiles"));
        final UpdateSequenceMode UPDATE_MODE = UpdateSequenceMode.valueOf(CIFReaderConfig.get("dt.cifreader.updating.mode"));

        // Make sure the files actually exist!
        File[] files = new File(CIF_INPUT_PATH.toString()).listFiles();

        if (files == null) {
            String message = "Unable to scan directory: %s"
                    .formatted(CIF_INPUT_PATH);

            reporter.error(message);

            throw new IllegalStateException(message);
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

        reporter.info(String.format("Created %d jobs", configs.size()));

        int filesDiscovered = (int) Stream.of(files)
                .filter(File::isFile)
                .count();

        int filesEligible = configs.size();

        reporter.info("Found %d eligible files"
                .formatted(filesEligible));

        if (cifFileType == CifFileType.UPDATE) {

            reporter.info("Validating CIF update sequence");

            configs = validateUpdateSequence(configs, UPDATE_MODE);
        }

        int filesValidated = configs.size();

        boolean sequenceInterrupted
                = filesValidated < filesEligible;

        boolean fileLimitReached
                = filesValidated > MAX_FILES;

        List<CIFImporter> jobs = configs.stream()
                .limit(MAX_FILES)
                .map(config -> new CIFImporter(config, repo))
                .toList();

        reporter.info("Returning %d jobs to run"
                .formatted(jobs.size()));

        return new DirectoryScanResult(
                jobs,
                filesDiscovered,
                filesEligible,
                filesValidated,
                sequenceInterrupted,
                fileLimitReached
        );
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

    private List<ProducerConsumerConfig> validateUpdateSequence(
            List<ProducerConsumerConfig> configs,
            UpdateSequenceMode mode) {

        if (configs.isEmpty()) {
            return List.of();
        }

        LocalDate expectedDate = repo.getLastParsedDate()
                .orElseThrow(() -> {
                    String message = "No successful import found";
                    reporter.error(message);
                    return new IllegalStateException(message);
                })
                .plusDays(1);

        List<ProducerConsumerConfig> validConfigs = new ArrayList<>();

        String previousFile = "No preceding file in this batch";

        for (ProducerConsumerConfig config : configs) {

            String currentFile = config.inputPath();

            LocalDate actualDate = config.extractDateTime()
                    .toLocalDate();

            if (!expectedDate.equals(actualDate)) {

                String errorString = """
                    Invalid CIF update sequence.
                    Expected date: %s
                    Actual date:   %s

                    Current file:  %s
                    Previous file: %s
                    """.formatted(
                        expectedDate,
                        actualDate,
                        currentFile,
                        previousFile
                );

                reporter.error(errorString);

                if (mode == UpdateSequenceMode.STRICT) {
                    throw new IllegalStateException(errorString);
                }

                reporter.warning(
                        "Processing restricted to %d valid updates."
                                .formatted(validConfigs.size())
                );

                break;
            }

            validConfigs.add(config);

            expectedDate = actualDate.plusDays(1);
            previousFile = currentFile;
        }

        return List.copyOf(validConfigs);
    }
}
