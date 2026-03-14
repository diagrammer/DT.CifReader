/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.pipeline;

import diagrammer.tools.com.cifreader.ProducerConsumerConfig;
import diagrammer.tools.com.cifreader.audit.ImportAuditRepository;
import diagrammer.tools.com.cifreader.consumer.LoggingRecordConsumer;
import diagrammer.tools.com.cifreader.reports.ImportReportCollector;
import java.util.List;

/**
 *
 * @author supershaun
 */
public abstract class AbstractImporter<Q> implements Runnable {

    protected final ProducerConsumerConfig pcc;
    protected final OutputPaths paths;
    protected final ImportAuditRepository repo;

    protected AbstractImporter(ProducerConsumerConfig pcc, ImportAuditRepository repo) {
        this.pcc = pcc;
        this.paths = pcc.createOutputPaths();
        this.repo = repo;
    }

    @Override
    public final void run() {
        ImportReportCollector report = createReportCollector();
        
        report.setSha256Hash(pcc.fileHash());
        
        System.getLogger(getClass().getName())
                .log(System.Logger.Level.INFO, "Hashing file {0}", pcc.inputPath());
        
        Q queues = createQueues();

        List<NamedTask> tasks = createTasks(queues, report);

        new CifPipelineRunner().runAll(tasks);

        logImportSummary(report);
        
        repo.recordSuccessfulImport(report.toReport());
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
