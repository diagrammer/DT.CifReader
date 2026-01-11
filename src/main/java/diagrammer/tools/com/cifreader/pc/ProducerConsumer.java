/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.pc;

import diagrammer.tools.com.cifreader.CIFReaderConfig;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

import diagrammer.tools.com.cifreader.cifrecord.composites.CIFBasicSchedule;
import diagrammer.tools.com.cifreader.cifrecord.composites.NormalisedStationEventRecord;
import diagrammer.tools.com.cifreader.cifrecord.fileheader.FileHeaderRecord;
import diagrammer.tools.com.cifreader.cifrecord.location.LocationRecord;
import diagrammer.tools.com.cifreader.serialisers.CSVSerialiser;
import diagrammer.tools.com.cifreader.serialisers.PostgreSQLScheduleCSVSerialiser;

/**
 *
 * @author supershaun
 */
public class ProducerConsumer {

    public void run() {
        // Paths
        String outputPath = CIFReaderConfig.get("output.file.path");
        
        // Outputting to:
        System.out.println("output.file.path : " + CIFReaderConfig.get("output.file.path"));
        System.out.println("output.file.path : " + CIFReaderConfig.get("output.file.path"));
        
        // Queueing Setups
        BlockingQueue<String> stringQueue = new ArrayBlockingQueue<>(1000);
        BlockingQueue<FileHeaderRecord> headerQueue = new ArrayBlockingQueue<>(1);
        BlockingQueue<LocationRecord> locationQueue = new ArrayBlockingQueue<>(1000);
        BlockingQueue<CIFBasicSchedule> scheduleQueue = new ArrayBlockingQueue<>(1000);
        BlockingQueue<CIFBasicSchedule> stationEventQueue = new ArrayBlockingQueue<>(1000);
        BlockingQueue<List<NormalisedStationEventRecord>> stationOutputEventQueue = new ArrayBlockingQueue<>(1000);

        // Producer - reads in a full CIF file
        Runnable stringProducer = new StringProducer(CIFReaderConfig.get("input.file.path"), stringQueue);

        // Tranformers - consumes one queue and places objects on another queue
        Runnable router = new BranchingRouterTransformer(stringQueue, headerQueue, locationQueue, scheduleQueue, stationEventQueue);
        Runnable stationEventTransformer = new NormalisedStationEventTransformer(stationEventQueue, stationOutputEventQueue);
        
        // Consumers - end up writing to disk
        Runnable headerConsumer = new RecordConsumer(new CSVSerialiser(), headerQueue, outputPath + CIFReaderConfig.get("output.header.csv"));
        Runnable locationConsumer = new RecordConsumer(new CSVSerialiser(), locationQueue, outputPath + CIFReaderConfig.get("output.location.csv"));
        Runnable scheduleConsumer = new RecordConsumer(new PostgreSQLScheduleCSVSerialiser(), scheduleQueue, outputPath + CIFReaderConfig.get("output.schedules.csv"), 10000);
        Runnable stationEventConsumer = new RecordListConsumer(new CSVSerialiser(), stationOutputEventQueue, outputPath + CIFReaderConfig.get("output.events.csv"));
        
        // Start it off!
        Thread startingThread = Thread.ofVirtual().name("stringProducer").start(stringProducer);
        Thread routingThread = Thread.ofVirtual().name("routingThread").start(router);
        Thread headerThread = Thread.ofVirtual().name("headerConsumer").start(headerConsumer);
        Thread locationThread = Thread.ofVirtual().name("locationConsumer").start(locationConsumer);
        Thread scheduleThread = Thread.ofVirtual().name("scheduleConsumer").start(scheduleConsumer);
        Thread stationEventThread = Thread.ofVirtual().name("scheduleToEventTransformer").start(stationEventTransformer);
        Thread stationEventConsumerThread = Thread.ofVirtual().name("stationEventConsumer").start(stationEventConsumer);
        
        try {
            startingThread.join();
            routingThread.join();
            headerThread.join();
            locationThread.join();
            scheduleThread.join();
            stationEventThread.join();
            stationEventConsumerThread.join();
        } catch (InterruptedException ex) {
            System.getLogger(ProducerConsumer.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        }
    }
}

