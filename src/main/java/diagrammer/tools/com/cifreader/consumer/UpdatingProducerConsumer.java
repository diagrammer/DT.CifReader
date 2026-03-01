/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.consumer;

import diagrammer.tools.com.cifreader.transformer.ReducedNormalisedStationEventTransformer;
import diagrammer.tools.com.cifreader.producer.StringProducer;
import diagrammer.tools.com.cifreader.CIFReaderConfig;
import diagrammer.tools.com.cifreader.ProducerConsumerConfig;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

import diagrammer.tools.com.cifreader.cifrecord.composites.CIFBasicSchedule;
import diagrammer.tools.com.cifreader.cifrecord.composites.ReducedNormalisedStationEventRecord;
import diagrammer.tools.com.cifreader.cifrecord.fileheader.FileHeaderRecord;
import diagrammer.tools.com.cifreader.cifrecord.location.CIFLocationUpdate;
import diagrammer.tools.com.cifreader.router.UpdateImportRouter;
import diagrammer.tools.com.cifreader.serialisers.CSVSerialiser;
import diagrammer.tools.com.cifreader.serialisers.PostgreSQLDeleteScheduleSerialiser;
import diagrammer.tools.com.cifreader.serialisers.PostgreSQLScheduleWithActionCSVSerialiser;

/**
 *
 * @author supershaun
 */
public class UpdatingProducerConsumer implements Runnable {

    // Paths
    private final String INPUT_PATH;
    private final String OUTPUT_PATH;

    // Inidivdual File Paths
    private final String HEADER_PATH;
    private final String TIPLOCS_PATH;
    private final String SCHEDULE_PATH;
    private final String SCHEDULE_DELETE_PATH;
    private final String STATION_EVENT_PATH;

    public UpdatingProducerConsumer() {
        // Paths
        INPUT_PATH = CIFReaderConfig.get("input.file.path");
        OUTPUT_PATH = CIFReaderConfig.get("output.file.path");

        // Inidivdual File Paths
        HEADER_PATH = OUTPUT_PATH + CIFReaderConfig.get("output.header.csv");
        TIPLOCS_PATH = OUTPUT_PATH + CIFReaderConfig.get("output.location.csv");
        SCHEDULE_PATH = OUTPUT_PATH + CIFReaderConfig.get("output.schedule.csv");
        SCHEDULE_DELETE_PATH = OUTPUT_PATH + CIFReaderConfig.get("output.schedule.delete.csv");
        STATION_EVENT_PATH = OUTPUT_PATH + CIFReaderConfig.get("output.events.csv");
    }

    public UpdatingProducerConsumer(ProducerConsumerConfig pcc) {
        INPUT_PATH = pcc.inputPath();
        OUTPUT_PATH = pcc.outputPath();

        // Inidivdual File Paths
        HEADER_PATH = OUTPUT_PATH + CIFReaderConfig.get("output.header.csv");
        TIPLOCS_PATH = OUTPUT_PATH + CIFReaderConfig.get("output.location.csv");
        SCHEDULE_PATH = OUTPUT_PATH + CIFReaderConfig.get("output.schedule.csv");
        SCHEDULE_DELETE_PATH = OUTPUT_PATH + CIFReaderConfig.get("output.schedule.delete.csv");
        STATION_EVENT_PATH = OUTPUT_PATH + CIFReaderConfig.get("output.events.csv");
    }

    @Override
    public void run() {

        // Outputting to:
        System.out.println("output.file.path : " + CIFReaderConfig.get("output.file.path"));

        // Queueing Setups for all modes
        BlockingQueue<String> stringQueue = new ArrayBlockingQueue<>(1000);
        BlockingQueue<FileHeaderRecord> headerQueue = new ArrayBlockingQueue<>(1);
        BlockingQueue<CIFLocationUpdate> locationQueue = new ArrayBlockingQueue<>(1000);
        BlockingQueue<CIFBasicSchedule> scheduleQueue = new ArrayBlockingQueue<>(1000);
        BlockingQueue<CIFBasicSchedule> scheduleDeletionQueue = new ArrayBlockingQueue<>(1000);
        BlockingQueue<CIFBasicSchedule> stationEventQueue = new ArrayBlockingQueue<>(1000);
        BlockingQueue<List<ReducedNormalisedStationEventRecord>> stationOutputEventQueue = new ArrayBlockingQueue<>(1000);

        // Producer - reads in a full CIF file
        Runnable stringProducer = new StringProducer(INPUT_PATH, stringQueue);

        // Tranformers - consumes one queue and places objects on another queue
        Runnable router = new UpdateImportRouter(stringQueue, headerQueue, locationQueue, scheduleQueue, scheduleDeletionQueue, stationEventQueue);
        Runnable stationEventTransformer = new ReducedNormalisedStationEventTransformer(stationEventQueue, stationOutputEventQueue);

        // Consumers - end up writing to disk
        Runnable headerConsumer = new RecordConsumer(new CSVSerialiser(), headerQueue, HEADER_PATH);
        Runnable locationConsumer = new RecordConsumer(new CSVSerialiser(), locationQueue, TIPLOCS_PATH);
        Runnable scheduleConsumer = new RecordConsumer(new PostgreSQLScheduleWithActionCSVSerialiser(), scheduleQueue, SCHEDULE_PATH, 10000);
        Runnable scheduleDeletionConsumer = new RecordConsumer(new PostgreSQLDeleteScheduleSerialiser(), scheduleDeletionQueue, SCHEDULE_DELETE_PATH);
        Runnable stationEventConsumer = new RecordListConsumer(new CSVSerialiser(), stationOutputEventQueue, STATION_EVENT_PATH);

        // Start it off!
        Thread startingThread = Thread.ofVirtual().name("stringProducer").start(stringProducer);
        Thread routingThread = Thread.ofVirtual().name("routingThread").start(router);
        Thread headerThread = Thread.ofVirtual().name("headerConsumer").start(headerConsumer);
        Thread locationThread = Thread.ofVirtual().name("locationConsumer").start(locationConsumer);
        Thread scheduleThread = Thread.ofVirtual().name("scheduleConsumer").start(scheduleConsumer);
        Thread scheduleDeletionThread = Thread.ofVirtual().name("scheduleDeleteConsumer").start(scheduleDeletionConsumer);
        Thread stationEventThread = Thread.ofVirtual().name("scheduleToEventTransformer").start(stationEventTransformer);
        Thread stationEventConsumerThread = Thread.ofVirtual().name("stationEventConsumer").start(stationEventConsumer);

        try {
            startingThread.join();
            routingThread.join();
            headerThread.join();
            locationThread.join();
            scheduleThread.join();
            scheduleDeletionThread.join();
            stationEventThread.join();
            stationEventConsumerThread.join();
        } catch (InterruptedException ex) {
            System.getLogger(UpdatingProducerConsumer.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        }
        
        System.out.println("Producer Consumer finished!!");
    }
}
