/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.pipeline;

import diagrammer.tools.com.cifreader.CIFReaderConfig;
import diagrammer.tools.com.cifreader.ProducerConsumerConfig;
import diagrammer.tools.com.cifreader.cifrecord.composites.CIFBasicSchedule;
import diagrammer.tools.com.cifreader.cifrecord.composites.ScheduleEventRecord;
import diagrammer.tools.com.cifreader.cifrecord.fileheader.FileHeaderRecord;
import diagrammer.tools.com.cifreader.cifrecord.location.CIFLocationRecord;
import diagrammer.tools.com.cifreader.cifrecord.location.LocationRecord;
import diagrammer.tools.com.cifreader.router.FullImportRouter;
import diagrammer.tools.com.cifreader.consumer.RecordConsumer;
import diagrammer.tools.com.cifreader.consumer.RecordListConsumer;
import diagrammer.tools.com.cifreader.producer.CIFLine;
import diagrammer.tools.com.cifreader.transformer.StationEventTransformer;
import diagrammer.tools.com.cifreader.producer.StringProducer;
import diagrammer.tools.com.cifreader.reports.ImportReportCollector;
import diagrammer.tools.com.cifreader.serialisers.CSVSerialiser;
import diagrammer.tools.com.cifreader.serialisers.PostgreSQLScheduleCSVSerialiser;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

/**
 *
 * @author supershaun
 */
public class FullImportProducerConsumer implements Runnable {

    // Paths
    private final String INPUT_PATH;
    private final String OUTPUT_PATH;

    // Inidivdual File Paths
    private final String HEADER_PATH;
    private final String TIPLOCS_PATH;
    private final String SCHEDULE_PATH;
    private final String STATION_EVENT_PATH;

    // Naming of threads
    private final String THREAD_SUFFIX;
    
    private final ImportReportCollector reportCollector;

    public FullImportProducerConsumer() {
        // Paths
        INPUT_PATH = CIFReaderConfig.get("input.file.path");
        OUTPUT_PATH = CIFReaderConfig.get("output.file.path");

        // Inidivdual File Paths
        HEADER_PATH = OUTPUT_PATH + CIFReaderConfig.get("output.header.csv");
        TIPLOCS_PATH = OUTPUT_PATH + CIFReaderConfig.get("output.location.csv");
        SCHEDULE_PATH = OUTPUT_PATH + CIFReaderConfig.get("output.schedule.csv");
        STATION_EVENT_PATH = OUTPUT_PATH + CIFReaderConfig.get("output.events.csv");

        THREAD_SUFFIX = "";
        
        this.reportCollector = new ImportReportCollector(INPUT_PATH, INPUT_PATH);
    }

    public FullImportProducerConsumer(ProducerConsumerConfig pcc) {
        INPUT_PATH = pcc.inputPath();
        OUTPUT_PATH = pcc.outputPath();

        // Inidivdual File Paths
        HEADER_PATH = OUTPUT_PATH + CIFReaderConfig.get("output.header.csv");
        TIPLOCS_PATH = OUTPUT_PATH + CIFReaderConfig.get("output.location.csv");
        SCHEDULE_PATH = OUTPUT_PATH + CIFReaderConfig.get("output.schedule.csv");
        STATION_EVENT_PATH = OUTPUT_PATH + CIFReaderConfig.get("output.events.csv");
        THREAD_SUFFIX = pcc.threadSuffix();
        
        this.reportCollector = new ImportReportCollector(OUTPUT_PATH, INPUT_PATH);
    }

    @Override
    public void run() {
        // Build queues
        BlockingQueue<CIFLine> stringQueue = new ArrayBlockingQueue<>(1000);
        BlockingQueue<FileHeaderRecord> headerQueue = new ArrayBlockingQueue<>(1);
        BlockingQueue<CIFLocationRecord> locationQueue = new ArrayBlockingQueue<>(1000);
        BlockingQueue<CIFBasicSchedule> scheduleQueue = new ArrayBlockingQueue<>(1000);
        BlockingQueue<CIFBasicSchedule> stationEventQueue = new ArrayBlockingQueue<>(1000);
        BlockingQueue<List<ScheduleEventRecord>> stationOutputEventQueue = new ArrayBlockingQueue<>(1000);

        // Producer - reads in a full CIF file
        Runnable stringProducer = new StringProducer(INPUT_PATH, stringQueue);

        // Tranformers - consumes one queue and places objects on another queue
        Runnable router = new FullImportRouter(stringQueue, headerQueue, locationQueue, scheduleQueue, stationEventQueue, reportCollector);
        Runnable stationEventTransformer = new StationEventTransformer(stationEventQueue, stationOutputEventQueue);

        // Consumers - end up writing to disk
        Runnable headerConsumer = new RecordConsumer(new CSVSerialiser(), headerQueue, HEADER_PATH, 1000, FileHeaderRecord.POISON_PILL);
        Runnable locationConsumer = new RecordConsumer(new CSVSerialiser(), locationQueue, TIPLOCS_PATH, 1000, LocationRecord.POISON_PILL);
        Runnable scheduleConsumer = new RecordConsumer(new PostgreSQLScheduleCSVSerialiser(), scheduleQueue, SCHEDULE_PATH, 10000, CIFBasicSchedule.POISON_PILL);
        Runnable stationEventConsumer = new RecordListConsumer(new CSVSerialiser(), stationOutputEventQueue, STATION_EVENT_PATH, 10000, CIFBasicSchedule.POISON_PILL);

        List<NamedTask> tasks = List.of(
                new NamedTask("producer_" + THREAD_SUFFIX, stringProducer),
                new NamedTask("router_" + THREAD_SUFFIX, router),
                new NamedTask("headerConsumer_" + THREAD_SUFFIX, headerConsumer),
                new NamedTask("locationConsumer_" + THREAD_SUFFIX, locationConsumer),
                new NamedTask("scheduleConsumer_" + THREAD_SUFFIX, scheduleConsumer),
                new NamedTask("stationEventTansformer_" + THREAD_SUFFIX, stationEventTransformer),
                new NamedTask("stationEventConsumer_" + THREAD_SUFFIX, stationEventConsumer)
        );

        new CifPipelineRunner().runAll(tasks);
    }
}
