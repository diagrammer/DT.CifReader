/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.pipeline;

import diagrammer.tools.com.cifreader.CIFReaderConfig;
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
    protected final CifRepository repo;

    protected AbstractImporter(ProducerConsumerConfig pcc, CifRepository repo) {
        this.pcc = pcc;
        this.repo = repo;
    }

    @Override
    public final void run() {
        try {
            prepareOutputDirectory();

            ImportReportCollector report = createReportCollector();

            report.setSha256Hash(pcc.fileHash());

            Q queues = createQueues();

            List<NamedTask> tasks = createTasks(queues, report);

            new CifPipelineRunner().runAll(tasks);

            logImportSummary(report);

             moveToCompletedDirectory();
            
            repo.recordSuccessfulImport(report.toReport());
        } catch (RuntimeException ex) {
            handleFailedImport(ex);
            throw (ex);
        }
    }

    protected abstract Q createQueues();

    protected abstract List<NamedTask> createTasks(Q queues, ImportReportCollector report);

    protected ImportReportCollector createReportCollector() {
        return new ImportReportCollector(pcc.processingDirectory().toString(), pcc.threadSuffix());
    }

    protected void logImportSummary(ImportReportCollector report) {
        LoggingRecordConsumer logging = new LoggingRecordConsumer(report.toReport());

        logging.run();

        System.getLogger(getClass().getName())
                .log(System.Logger.Level.INFO, report.toString());
    }

    private void prepareOutputDirectory() {
        try {
            Files.createDirectory(
                    pcc.processingDirectory()
            );
        } catch (IOException ex) {
            throw new UncheckedIOException(
                    "Failed to prepare output directory: "
                    + pcc.processingDirectory(), ex);
        }
    }

    private void moveToCompletedDirectory() {
        try {
            Files.move(
                    pcc.processingDirectory(),
                    pcc.completedDirectory()
            );
        } catch (IOException ex) {
            throw new UncheckedIOException(
                    "Failed to move output directory from "
                    + pcc.processingDirectory()
                    + " to "
                    + pcc.completedDirectory(), ex);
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

    protected final Path resolveOutputPath(String configKey) {
        return pcc.processingDirectory()
                .resolve(CIFReaderConfig.get(configKey));
    }
}
