/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.router;

import diagrammer.tools.com.cifreader.cifbuilder.AssociationBuilder;
import diagrammer.tools.com.cifreader.cifbuilder.CIFBuilder;
import diagrammer.tools.com.cifreader.cifbuilder.EndOfFileBuilder;
import diagrammer.tools.com.cifreader.cifbuilder.HeaderBuilder;
import diagrammer.tools.com.cifreader.cifbuilder.ScheduleBuilder;
import diagrammer.tools.com.cifreader.cifbuilder.LocationBuilder;
import diagrammer.tools.com.cifreader.cifrecord.composites.CIFBasicSchedule;
import diagrammer.tools.com.cifreader.cifrecord.fileheader.FileHeaderRecord;
import diagrammer.tools.com.cifreader.cifrecord.location.CIFLocationRecord;
import diagrammer.tools.com.cifreader.pipeline.FullImportQueues;
import diagrammer.tools.com.cifreader.producer.CIFLine;
import diagrammer.tools.com.cifreader.reports.ImportReportCollector;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 *
 * @author supershaun
 */
public class FullImportRouter implements Runnable {

    private final BlockingQueue<CIFLine> stringQueue;
    private final BlockingQueue<FileHeaderRecord> headerQueue;
    private final BlockingQueue<CIFLocationRecord> locationQueue;
    private final BlockingQueue<CIFBasicSchedule> scheduleQueue;
    private final BlockingQueue<CIFBasicSchedule> stationEventQueue;
    
    private final ImportReportCollector collector;

    private final Map<String, CIFBuilder> parsers;

    public FullImportRouter(BlockingQueue<CIFLine> stringQueue, 
            BlockingQueue<FileHeaderRecord> headerQueue, 
            BlockingQueue<CIFLocationRecord> locationQueue, 
            BlockingQueue<CIFBasicSchedule> scheduleQueue, 
            BlockingQueue<CIFBasicSchedule> stationEventQueue,
            ImportReportCollector collector) {
        this.stringQueue = stringQueue;
        this.headerQueue = headerQueue;
        this.locationQueue = locationQueue;
        this.scheduleQueue = scheduleQueue;
        this.stationEventQueue = stationEventQueue;
        this.collector = collector;

        // Used for parsing the file. Each bulider places a completed object on the queue for processing by other consumers.
        CIFBuilder headerBuilder = new HeaderBuilder(this.headerQueue, this.collector);
        CIFBuilder locationBuilder = new LocationBuilder(this.locationQueue, this.collector);
        CIFBuilder assBuilder = new AssociationBuilder();
        CIFBuilder scheduleBuilder = new ScheduleBuilder(List.of(this.scheduleQueue, this.stationEventQueue));
        CIFBuilder endOfFileBuilder = new EndOfFileBuilder();

        // Used for routing to the appropriate parsers
        parsers = new HashMap<>();

        // Build the route map
        headerBuilder.getParsers().forEach((recordType) -> {
            parsers.put(recordType, headerBuilder);
        });

        locationBuilder.getParsers().forEach((recordType) -> {
            parsers.put(recordType, locationBuilder);
        });

        assBuilder.getParsers().forEach((recordType) -> {
            parsers.put(recordType, assBuilder);
        });

        scheduleBuilder.getParsers().forEach((recordType) -> {
            parsers.put(recordType, scheduleBuilder);
        });

        endOfFileBuilder.getParsers().forEach((recordType) -> {
            parsers.put(recordType, endOfFileBuilder);
        });
    }
    
    public FullImportRouter(FullImportQueues queues, ImportReportCollector collector) {
        this(queues.stringQueue(), queues.headerQueue(), queues.locationQueue(), queues.scheduleQueue(), queues.stationEventQueue(), collector);
    }

    @Override
    public void run() {
        // Start the loop!
        CIFLine currentLine;
        String currentRecordType;

        Integer attempts = 0;
        
        System.getLogger(FullImportRouter.class.getName()).log(System.Logger.Level.INFO, "{0} now running", Thread.currentThread().getName());

        while (attempts < 3) {
            try {
                currentLine = stringQueue.poll(500, TimeUnit.MILLISECONDS);

                if (currentLine == null) {
                    // Let's go around again!
                    attempts++;
                    System.getLogger(FullImportRouter.class.getName()).log(System.Logger.Level.WARNING, "{0} Failed to get a record, retrying", Thread.currentThread().getName());
                } else {
                    // Take the fist two characters of the line, which matches up to one of the parsers (e.g. LO, LI, BS etc)
                    attempts = 0;
                    currentRecordType = currentLine.line().substring(0, 2);
                    
                    CIFBuilder builder = parsers.get(currentRecordType);
                    
                    if(builder == null) {
                        System.getLogger(FullImportRouter.class.getName()).log(System.Logger.Level.WARNING, "Unknown record type {0} on line {1}", new Object[]{currentRecordType, currentLine.line()});
                        continue;
                    }
                    
                    builder.addLine(currentLine.line());
                }
            } catch (InterruptedException ex) {
                System.getLogger(FullImportRouter.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
                Thread.currentThread().interrupt();
            }
        }
        
         System.getLogger(FullImportRouter.class.getName()).log(System.Logger.Level.INFO, "{0} finishing up (hit retry count)", Thread.currentThread().getName());
    }
}
