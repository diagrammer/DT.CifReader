/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.pipeline;

import diagrammer.tools.com.cifreader.ProducerConsumerConfig;
import diagrammer.tools.com.cifreader.reports.ImportReportCollector;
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
        Q queues = createQueues();
        
        ImportReportCollector report = new ImportReportCollector(pcc.inputPath(), pcc.threadSuffix());

        List<NamedTask> tasks = createTasks(queues, report);

        new CifPipelineRunner().runAll(tasks);

        logImportSummary(report);
    }

    protected abstract Q createQueues();

    protected abstract List<NamedTask> createTasks(Q queues, ImportReportCollector report);

    protected ImportReportCollector createReportCollector() {
        return new ImportReportCollector(pcc.inputPath(), pcc.threadSuffix());
    }

    protected void logImportSummary(ImportReportCollector report) {
        System.getLogger(getClass().getName())
                .log(System.Logger.Level.INFO, report.toString());
    }

}
