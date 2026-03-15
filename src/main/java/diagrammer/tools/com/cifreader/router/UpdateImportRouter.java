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
import diagrammer.tools.com.cifreader.cifbuilder.update.UpdateScheduleBuilder;
import diagrammer.tools.com.cifreader.cifrecord.composites.CIFBasicSchedule;
import diagrammer.tools.com.cifreader.cifrecord.fileheader.FileHeaderRecord;
import diagrammer.tools.com.cifreader.cifrecord.location.CIFLocationRecord;
import diagrammer.tools.com.cifreader.pipeline.UpdateImportQueues;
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
public class UpdateImportRouter implements Runnable {

    private final BlockingQueue<CIFLine> stringQueue;
    private final BlockingQueue<FileHeaderRecord> headerQueue;
    private final BlockingQueue<CIFLocationRecord> locationQueue;
    private final BlockingQueue<CIFBasicSchedule> scheduleQueue;
    private final BlockingQueue<CIFBasicSchedule> deleteScheduleQueue;
    private final BlockingQueue<CIFBasicSchedule> stationEventQueue;

    private final Map<String, CIFBuilder> parsers;

    private final ImportReportCollector reportCollector;

    public UpdateImportRouter(BlockingQueue<CIFLine> stringQueue,
            BlockingQueue<FileHeaderRecord> headerQueue,
            BlockingQueue<CIFLocationRecord> locationQueue,
            BlockingQueue<CIFBasicSchedule> scheduleQueue,
            BlockingQueue<CIFBasicSchedule> deleteScheduleQueue,
            BlockingQueue<CIFBasicSchedule> stationEventQueue,
            ImportReportCollector reportCollector) {
        this.stringQueue = stringQueue;
        this.headerQueue = headerQueue;
        this.locationQueue = locationQueue;
        this.scheduleQueue = scheduleQueue;
        this.deleteScheduleQueue = deleteScheduleQueue;
        this.stationEventQueue = stationEventQueue;
        this.reportCollector = reportCollector;

        // Used for parsing the file. Each bulider places a completed object on the queue for processing by other consumers.
        CIFBuilder headerBuilder = new HeaderBuilder(this.headerQueue, this.reportCollector);
        CIFBuilder locationBuilder = new LocationBuilder(this.locationQueue, this.reportCollector);
        CIFBuilder assBuilder = new AssociationBuilder();
        CIFBuilder scheduleBuilder = new UpdateScheduleBuilder(List.of(this.scheduleQueue, this.stationEventQueue), this.deleteScheduleQueue, this.reportCollector);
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

    public UpdateImportRouter(UpdateImportQueues queues, ImportReportCollector collector) {
        this(queues.stringQueue(), queues.headerQueue(), queues.locationQueue(), queues.scheduleQueue(), queues.scheduleDeleteQueue(), queues.stationEventQueue(), collector);
    }

    @Override
    public void run() {
        System.getLogger(UpdateImportRouter.class.getName()).log(System.Logger.Level.INFO, "{0} now running", Thread.currentThread().getName());

        // Start the loop!
        CIFLine currentLine = new CIFLine(0, "");
        String currentRecordType;

        while (true) {
            try {
                currentLine = stringQueue.take();

                if (currentLine.isPoisonPill()) {
                    // Stop the processing
                    boolean headerPill = headerQueue.offer(FileHeaderRecord.POISON_PILL, 1, TimeUnit.SECONDS);
                    boolean locationPill = locationQueue.offer(CIFLocationRecord.POISON_PILL, 1, TimeUnit.SECONDS);
                    boolean schedulePill = scheduleQueue.offer(CIFBasicSchedule.POISON_PILL, 1, TimeUnit.SECONDS);
                    boolean deleteSchedulePill = deleteScheduleQueue.offer(CIFBasicSchedule.POISON_PILL, 1, TimeUnit.SECONDS);
                    boolean stationEventPill = stationEventQueue.offer(CIFBasicSchedule.POISON_PILL, 1, TimeUnit.SECONDS);

                    /*
                        this.headerQueue = headerQueue;
                        this.locationQueue = locationQueue;
                        this.scheduleQueue = scheduleQueue;
                        this.deleteScheduleQueue = deleteScheduleQueue;
                        this.stationEventQueue = stationEventQueue;
                    */
                    
                    System.getLogger(UpdateImportRouter.class.getName()).log(System.Logger.Level.WARNING,
                            "{0} Poison pill results: \nheaderPill {1} \nlocationPill {2} \nschedulePill {3} \ndeletSchedulePill {4} \nstationEventPill {5} ",
                            new Object[]{Thread.currentThread().getName(), headerPill, locationPill, schedulePill, deleteSchedulePill, stationEventPill});
                    return;
                }

                // Take the fist two characters of the line, which matches up to one of the parsers (e.g. LO, LI, BS etc)
                currentRecordType = currentLine.line().substring(0, 2);

                CIFBuilder builder = parsers.get(currentRecordType);

                if (builder == null) {
                    System.getLogger(FullImportRouter.class.getName()).log(System.Logger.Level.WARNING, "Unknown record type {0} on line {1}", new Object[]{currentRecordType, currentLine.line()});
                    continue;
                }

                builder.addLine(currentLine.line());

            } catch (InterruptedException ex) {
                System.getLogger(UpdateImportRouter.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
                Thread.currentThread().interrupt();
            }
        }
    }
}
