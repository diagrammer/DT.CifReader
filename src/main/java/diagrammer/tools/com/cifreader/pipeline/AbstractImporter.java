/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.pipeline;

import diagrammer.tools.com.cifreader.ProducerConsumerConfig;
import diagrammer.tools.com.cifreader.audit.CifRepository;
import diagrammer.tools.com.cifreader.consumer.LoggingRecordConsumer;
import diagrammer.tools.com.cifreader.reports.ImportReportCollector;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 *
 * @author supershaun
 */
public abstract class AbstractImporter<Q> implements Runnable {

    protected final ProducerConsumerConfig pcc;
    protected final OutputPaths paths;
    protected final CifRepository repo;

    protected AbstractImporter(ProducerConsumerConfig pcc, CifRepository repo) {
        this.pcc = pcc;
        this.paths = pcc.createOutputPaths();
        this.repo = repo;
    }

    @Override
    public final void run() {
        try {
            prepareOutputDirectory();

            ImportReportCollector report = createReportCollector();

            report.setSha256Hash(pcc.fileHash());

            System.getLogger(getClass().getName())
                    .log(System.Logger.Level.INFO, "Hashing file {0}", pcc.inputPath());

            Q queues = createQueues();

            List<NamedTask> tasks = createTasks(queues, report);

            new CifPipelineRunner().runAll(tasks);

            System.out.println("Pipeline completed successfully");

            logImportSummary(report);
            
            System.out.println("Import summary completed");

            repo.recordSuccessfulImport(report.toReport());
            
            System.out.println("Database audit completed");
        } catch (RuntimeException ex) {
            handleFailedImport(ex);
            throw (ex);
        }
    }

    protected abstract Q createQueues();

    protected abstract List<NamedTask> createTasks(Q queues, ImportReportCollector report);

    protected ImportReportCollector createReportCollector() {
        return new ImportReportCollector(pcc.outputPath(), pcc.threadSuffix());
    }

    protected void logImportSummary(ImportReportCollector report) {
        LoggingRecordConsumer logging = new LoggingRecordConsumer(report.toReport());

        logging.run();

        System.getLogger(getClass().getName())
                .log(System.Logger.Level.INFO, report.toString());
    }

    private void prepareOutputDirectory() {
        try {
            Files.createDirectories(Path.of(pcc.outputPath()));
        } catch (IOException ex) {
            throw new UncheckedIOException(
                    "Failed to prepare output directory: "
                    + pcc.outputPath(), ex);
        }
    }

    private void handleFailedImport(RuntimeException failure) {
        try {
            repo.recordFailedImport(
                    Path.of(pcc.inputPath()).getFileName().toString(),
                    pcc.fileHash(),
                    failure.toString());

        } catch (RuntimeException auditFailure) {
            failure.addSuppressed(auditFailure);
        }
    }
}
