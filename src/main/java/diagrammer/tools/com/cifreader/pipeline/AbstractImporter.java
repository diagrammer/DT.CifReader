/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.pipeline;

import diagrammer.tools.com.cifreader.ProducerConsumerConfig;
import diagrammer.tools.com.cifreader.audit.HashAuditEntry;
import diagrammer.tools.com.cifreader.consumer.LoggingRecordConsumer;
import diagrammer.tools.com.cifreader.reports.ImportReportCollector;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

/**
 *
 * @author supershaun
 */
public abstract class AbstractImporter<Q> implements Runnable {

    protected final ProducerConsumerConfig pcc;
    protected final OutputPaths paths;

    protected AbstractImporter(ProducerConsumerConfig pcc) {
        this.pcc = pcc;
        this.paths = pcc.createOutputPaths();
    }

    @Override
    public final void run() {
        ImportReportCollector report = createReportCollector();
        
        System.getLogger(getClass().getName())
                .log(System.Logger.Level.INFO, "Hashing file {0}", pcc.inputPath());
        
        String sha256FileHash = FileHash.sha256(Path.of(pcc.inputPath()));
        
        report.setSha256Hash(sha256FileHash);
        
        if(pcc.registry().hashExists(sha256FileHash)) {
            System.getLogger(getClass().getName()).log(System.Logger.Level.INFO, "This file has been seen before (exists in hashes) - skipping");
            return;
        }
        
        Q queues = createQueues();

        List<NamedTask> tasks = createTasks(queues, report);

        new CifPipelineRunner().runAll(tasks);

        logImportSummary(report);
        
        pcc.registry().registerSuccessfulHash(new HashAuditEntry(sha256FileHash, pcc.inputPath(), LocalDateTime.now().toString()));
        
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

}
