/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.pipeline;

import diagrammer.tools.com.cifreader.ProducerConsumerConfig;
import diagrammer.tools.com.cifreader.audit.CifRepository;
import diagrammer.tools.com.cifreader.cifrecord.composites.CIFBasicSchedule;
import diagrammer.tools.com.cifreader.cifrecord.composites.ScheduleEventRecord;
import diagrammer.tools.com.cifreader.cifrecord.fileheader.FileHeaderRecord;
import diagrammer.tools.com.cifreader.cifrecord.location.CIFLocationRecord;
import diagrammer.tools.com.cifreader.consumer.RecordConsumer;
import diagrammer.tools.com.cifreader.consumer.RecordListConsumer;
import diagrammer.tools.com.cifreader.producer.StringProducer;
import diagrammer.tools.com.cifreader.reports.ImportReportCollector;
import diagrammer.tools.com.cifreader.router.CIFImportRouter;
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
public class CIFImporter extends AbstractImporter<CIFImportQueues> {

    public CIFImporter(ProducerConsumerConfig pcc, CifRepository repo) {
        super(pcc, repo);
    }

    @Override
    protected CIFImportQueues createQueues() {
        return new CIFImportQueues(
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
    protected List<NamedTask> createTasks(CIFImportQueues queues, ImportReportCollector collector) {
        // Producer - reads in a full CIF file
        Runnable stringProducer = new StringProducer(pcc.inputPath(), queues.stringQueue());

        // Tranformers - consumes one queue and places objects on another queue
        Runnable router = new CIFImportRouter(queues, collector);
        Runnable stationEventTransformer = new StationEventTransformer(queues, collector);

        // Consumers - end up writing to disk
        Runnable headerConsumer = new RecordConsumer<>(new CSVSerialiser(), 
                queues.headerQueue(), 
                resolveOutputPath("output.header.csv"), 
                1024, 
                FileHeaderRecord.POISON_PILL);
        
        Runnable locationConsumer = new RecordConsumer<>(new CSVSerialiser(), 
                queues.locationQueue(), 
                resolveOutputPath("output.location.csv"), 
                100000, 
                CIFLocationRecord.POISON_PILL);
        
        Runnable scheduleConsumer = new RecordConsumer<>(new PostgreSQLScheduleCSVSerialiser(), 
                queues.scheduleQueue(), 
                resolveOutputPath("output.schedule.csv"), 
                10000, 
                CIFBasicSchedule.POISON_PILL);
        
        Runnable scheduleDeletionConsumer = new RecordConsumer<>(new PostgreSQLDeleteScheduleSerialiser(), 
                queues.scheduleDeleteQueue(), 
                resolveOutputPath("output.schedule.delete.csv"), 
                10000, 
                CIFBasicSchedule.POISON_PILL);
        
        Runnable stationEventConsumer = new RecordListConsumer<>(new CSVSerialiser(), 
                queues.stationOutputEventQueue(), 
                resolveOutputPath("output.events.csv"), 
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
