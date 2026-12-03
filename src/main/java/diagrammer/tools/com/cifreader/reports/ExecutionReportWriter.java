/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.reports;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import diagrammer.tools.com.cifreader.CIFReaderConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;

/**
 *
 * @author supershaun
 */
public class ExecutionReportWriter {

    private static final DateTimeFormatter FILE_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

    private final Path loggingDirectory;
    private final ObjectMapper mapper;

    public ExecutionReportWriter() {
        this.loggingDirectory = Path.of(CIFReaderConfig.getRequiredEnv("DT_CIF_ROOT")).resolve("901-Logging");

        this.mapper = new ObjectMapper();
        this.mapper.findAndRegisterModules();
        this.mapper.enable(SerializationFeature.INDENT_OUTPUT);
        this.mapper.disable(
                SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    public Path write(ExecutionReport report, String mode)
            throws IOException {

        Files.createDirectories(loggingDirectory);

        String filename = report.startedAt().format(FILE_FORMAT)
                + "-" + mode + ".json";

        Path outputPath = loggingDirectory.resolve(filename);

        mapper.writeValue(outputPath.toFile(), report);

        return outputPath;
    }
}
