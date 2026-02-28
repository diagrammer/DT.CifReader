/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.pc;

import diagrammer.tools.com.cifreader.cifbuilder.AssociationBuilder;
import diagrammer.tools.com.cifreader.cifbuilder.CIFBuilder;
import diagrammer.tools.com.cifreader.cifbuilder.HeaderBuilder;
import diagrammer.tools.com.cifreader.cifbuilder.LocationBuilder;
import diagrammer.tools.com.cifreader.cifbuilder.ScheduleBuilder;
import diagrammer.tools.com.cifreader.cifrecord.composites.CIFBasicSchedule;
import diagrammer.tools.com.cifreader.cifrecord.fileheader.FileHeaderRecord;
import diagrammer.tools.com.cifreader.cifrecord.location.InsertLocationRecord;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.BlockingQueue;

/**
 *
 * @author supershaun
 */
public class RouterTransformer implements Runnable {

    private final BlockingQueue<String> stringQueue;
    private final BlockingQueue<FileHeaderRecord> headerQueue;
    private final BlockingQueue<InsertLocationRecord> locationQueue;
    private final BlockingQueue<CIFBasicSchedule> scheduleQueue;
    
    private final Map<String, CIFBuilder> parsers;

    public RouterTransformer(BlockingQueue<String> stringQueue, BlockingQueue<FileHeaderRecord> headerQueue, BlockingQueue<InsertLocationRecord> locationQueue, BlockingQueue<CIFBasicSchedule> scheduleQueue) {
        this.stringQueue = stringQueue;
        this.headerQueue = headerQueue;
        this.locationQueue = locationQueue;
        this.scheduleQueue = scheduleQueue;

        // Used for parsing the file. Each bulider places a completed object on the queue for processing by other consumers.
        CIFBuilder headerBuilder = new HeaderBuilder(this.headerQueue);
        CIFBuilder locationBuilder = new LocationBuilder(this.locationQueue);
        CIFBuilder assBuilder = new AssociationBuilder();
        CIFBuilder scheduleBuilder = new ScheduleBuilder(this.scheduleQueue);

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
    }

    @Override
    public void run() {
        // Start the loop!
        String currentLine;
        String currentRecordType;

        while (true) {
            try {
                currentLine = stringQueue.take();
                currentRecordType = currentLine.substring(0, 2);
                parsers.get(currentRecordType).addLine(currentLine);
            } catch (InterruptedException ex) {
                System.getLogger(RouterTransformer.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
            }
        }

    }
}
