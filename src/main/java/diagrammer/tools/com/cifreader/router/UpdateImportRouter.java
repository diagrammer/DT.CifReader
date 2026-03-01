/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.router;

import diagrammer.tools.com.cifreader.cifbuilder.AssociationBuilder;
import diagrammer.tools.com.cifreader.cifbuilder.CIFBuilder;
import diagrammer.tools.com.cifreader.cifbuilder.EndOfFileBuilder;
import diagrammer.tools.com.cifreader.cifbuilder.HeaderBuilder;
import diagrammer.tools.com.cifreader.cifbuilder.LocationBuilder;
import diagrammer.tools.com.cifreader.cifbuilder.ScheduleBuilderMultiOutputQueue;
import diagrammer.tools.com.cifreader.cifrecord.composites.CIFBasicSchedule;
import diagrammer.tools.com.cifreader.cifrecord.fileheader.FileHeaderRecord;
import diagrammer.tools.com.cifreader.cifrecord.location.LocationRecord;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 *
 * @author supershaun
 */
public class UpdateImportRouter implements Runnable {

    private final BlockingQueue<String> stringQueue;
    private final BlockingQueue<FileHeaderRecord> headerQueue;
    private final BlockingQueue<LocationRecord> upsertLocationQueue;
    private final BlockingQueue<LocationRecord> deleteLocationQueue;
    private final BlockingQueue<CIFBasicSchedule> upsertScheduleQueue;
    private final BlockingQueue<CIFBasicSchedule> deleteScheduleQueue;
    private final BlockingQueue<CIFBasicSchedule> stationEventQueue;

    private final Map<String, CIFBuilder> parsers;

    public UpdateImportRouter(BlockingQueue<String> stringQueue, 
            BlockingQueue<FileHeaderRecord> headerQueue, 
            BlockingQueue<LocationRecord> locationQueue, 
            BlockingQueue<LocationRecord> deleteLocationQueue, 
            BlockingQueue<CIFBasicSchedule> scheduleQueue, 
            BlockingQueue<CIFBasicSchedule> deleteScheduleQueue, 
            BlockingQueue<CIFBasicSchedule> stationEventQueue) {
        this.stringQueue = stringQueue;
        this.headerQueue = headerQueue;
        this.upsertLocationQueue = locationQueue;
        this.deleteLocationQueue = deleteLocationQueue;
        this.upsertScheduleQueue = scheduleQueue;
        this.deleteScheduleQueue = deleteScheduleQueue;
        this.stationEventQueue = stationEventQueue;

        // Used for parsing the file. Each bulider places a completed object on the queue for processing by other consumers.
        CIFBuilder headerBuilder = new HeaderBuilder(this.headerQueue);
        CIFBuilder locationBuilder = new LocationBuilder(this.upsertLocationQueue);
        CIFBuilder assBuilder = new AssociationBuilder();
        CIFBuilder scheduleBuilder = new ScheduleBuilderMultiOutputQueue(List.of(this.upsertScheduleQueue, this.stationEventQueue));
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

    @Override
    public void run() {
        // Start the loop!
        String currentLine;
        String currentRecordType;

        Integer attempts = 0;

        while (attempts < 3) {
            try {
                currentLine = stringQueue.poll(500, TimeUnit.MILLISECONDS);

                if (currentLine == null) {
                    // Let's go around again!
                    attempts++;
                    System.out.println(Thread.currentThread().getName() + ":: Failed to get a record, retrying");
                } else {
                    // Take the fist two characters of the line, which matches up to one of the parsers (e.g. LO, LI, BS etc)
                    attempts = 0;
                    currentRecordType = currentLine.substring(0, 2);
                    parsers.get(currentRecordType).addLine(currentLine);
                }
            } catch (InterruptedException ex) {
                System.getLogger(UpdateImportRouter.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
            }
        }
        
         System.out.println(Thread.currentThread().getName() +" hit retry attempts. Finishing up");
    }
}
