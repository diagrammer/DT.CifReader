/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.pipeline;

import diagrammer.tools.com.cifreader.ProducerConsumerConfig;
import diagrammer.tools.com.cifreader.audit.ImportAuditRepository;
import diagrammer.tools.com.cifreader.cifrecord.composites.CIFBasicSchedule;
import diagrammer.tools.com.cifreader.cifrecord.composites.ScheduleEventRecord;
import diagrammer.tools.com.cifreader.cifrecord.fileheader.FileHeaderRecord;
import diagrammer.tools.com.cifreader.cifrecord.location.CIFLocationRecord;
import diagrammer.tools.com.cifreader.consumer.RecordConsumer;
import diagrammer.tools.com.cifreader.consumer.RecordListConsumer;
import diagrammer.tools.com.cifreader.producer.StringProducer;
import diagrammer.tools.com.cifreader.reports.ImportReportCollector;
import diagrammer.tools.com.cifreader.router.UpdateImportRouter;
import diagrammer.tools.com.cifreader.serialisers.CSVSerialiser;
import diagrammer.tools.com.cifreader.serialisers.PostgreSQLDeleteScheduleSerialiser;
import diagrammer.tools.com.cifreader.serialisers.PostgreSQLScheduleCSVSerialiser;
import diagrammer.tools.com.cifreader.transformer.StationEventTransformer;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;

/**
 *
 * @author supershaun
 */
public class UpdateImporter extends AbstractImporter<UpdateImportQueues> {

    public UpdateImporter(ProducerConsumerConfig pcc, ImportAuditRepository repo) {
        super(pcc, repo);
    }

    @Override
    protected UpdateImportQueues createQueues() {
        return new UpdateImportQueues(
                new ArrayBlockingQueue<>(1000),
                new ArrayBlockingQueue<>(1),
                new ArrayBlockingQueue<>(1000),
                new ArrayBlockingQueue<>(1000),
                new ArrayBlockingQueue<>(1000),
                new ArrayBlockingQueue<>(1000),
                new ArrayBlockingQueue<>(1000)
        );
    }

    @Override
    protected List<NamedTask> createTasks(UpdateImportQueues queues, ImportReportCollector reportCollector) {
        // Producer - reads in a full CIF file
        Runnable stringProducer = new StringProducer(pcc.inputPath(), queues.stringQueue());

        // Tranformers - consumes one queue and places objects on another queue
        Runnable router = new UpdateImportRouter(queues, reportCollector);
        Runnable stationEventTransformer = new StationEventTransformer(queues, reportCollector);

        // Consumers - end up writing to disk
        Runnable headerConsumer = new RecordConsumer<>(new CSVSerialiser(), 
                queues.headerQueue(), 
                paths.headerPath(), 
                1024, 
                FileHeaderRecord.POISON_PILL);
        
        Runnable locationConsumer = new RecordConsumer<>(new CSVSerialiser(), 
                queues.locationQueue(), 
                paths.tiplocsPath(), 
                100000, 
                CIFLocationRecord.POISON_PILL);
        
        Runnable scheduleConsumer = new RecordConsumer<>(new PostgreSQLScheduleCSVSerialiser(), 
                queues.scheduleQueue(), 
                paths.schedulePath(), 
                10000, 
                CIFBasicSchedule.POISON_PILL);
        
        Runnable scheduleDeletionConsumer = new RecordConsumer<>(new PostgreSQLDeleteScheduleSerialiser(), 
                queues.scheduleDeleteQueue(), 
                paths.scheduleDeletePath(), 
                10000, 
                CIFBasicSchedule.POISON_PILL);
        
        Runnable stationEventConsumer = new RecordListConsumer<>(new CSVSerialiser(), 
                queues.stationOutputEventQueue(), 
                paths.stationEventPath(), 
                10000, 
                ScheduleEventRecord.POISON_PILL);
        
        return List.of(
                new NamedTask("producer_" + pcc.threadSuffix(), stringProducer),
                new NamedTask("router_" + pcc.threadSuffix(), router),
                new NamedTask("headerConsumer_" + pcc.threadSuffix(), headerConsumer),
                new NamedTask("locationConsumer_" + pcc.threadSuffix(), locationConsumer),
                new NamedTask("scheduleConsumer_" + pcc.threadSuffix(), scheduleConsumer),
                new NamedTask("scheduleDeleteConsumer_" + pcc.threadSuffix(), scheduleDeletionConsumer),
                new NamedTask("stationEventTansformer_" + pcc.threadSuffix(), stationEventTransformer),
                new NamedTask("stationEventConsumer_" + pcc.threadSuffix(), stationEventConsumer)
        );
    }

}
