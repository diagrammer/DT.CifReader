/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.transformer;

import diagrammer.tools.com.cifreader.cifrecord.composites.CIFBasicSchedule;
import diagrammer.tools.com.cifreader.cifrecord.composites.ScheduleEventRecord;
import diagrammer.tools.com.cifreader.pipeline.CIFImportQueues;
import diagrammer.tools.com.cifreader.reports.ImportReportCollector;
import diagrammer.tools.com.cifreader.serialisers.StationEventSerialiser;
import diagrammer.tools.com.cifreader.serialisers.Serialiser;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;

/**
 *
 * @author supershaun
 */
public class StationEventTransformer implements Runnable {

    private final BlockingQueue<CIFBasicSchedule> scheduleQueue;
    private final BlockingQueue<List<ScheduleEventRecord>> outputQueue;
    private final Serialiser<List<ScheduleEventRecord>> serialiser;
    private final ImportReportCollector reportCollector;

    public final List<List<ScheduleEventRecord>> rejectedOfferings;

    public StationEventTransformer(BlockingQueue<CIFBasicSchedule> scheduleQueue, BlockingQueue<List<ScheduleEventRecord>> outputQueue, ImportReportCollector collector) {
        this.scheduleQueue = scheduleQueue;
        this.outputQueue = outputQueue;
        this.serialiser = new StationEventSerialiser();
        this.rejectedOfferings = new ArrayList<>();
        this.reportCollector = collector;
    }

    public StationEventTransformer(BlockingQueue<CIFBasicSchedule> scheduleQueue, BlockingQueue<List<ScheduleEventRecord>> outputQueue) {
        this(scheduleQueue, outputQueue, new ImportReportCollector("", ""));
    }

    public StationEventTransformer(CIFImportQueues queues, ImportReportCollector collector) {
        this(queues.stationEventQueue(), queues.stationOutputEventQueue(), collector);
    }

    @Override
    public void run() {
        System.getLogger(StationEventTransformer.class.getName()).log(System.Logger.Level.INFO, "{0} now running", Thread.currentThread().getName());

        // Start the loop!
        CIFBasicSchedule currentSchedule;

        if (true) {
            throw new IllegalStateException("Deliberate test failure");
        }

        while (true) {
            try {
                currentSchedule = scheduleQueue.take();

                if (currentSchedule.isPoisonPill()) {
                    // Stop everything!
                    System.getLogger(StationEventTransformer.class.getName()).log(System.Logger.Level.INFO, "{0} Poison pill. Flushing and finishing", Thread.currentThread().getName());
                    System.getLogger(StationEventTransformer.class.getName()).log(System.Logger.Level.INFO, "{0} Items left to process: {1} ", new Object[]{Thread.currentThread().getName(), scheduleQueue.size()});
                    outputQueue.put(List.of(ScheduleEventRecord.POISON_PILL));
                    return;
                }

                if (!currentSchedule.scheduleHeader().STP_INDICATOR().equals("C")) {
                    List<ScheduleEventRecord> events = serialiser.write(currentSchedule);
                    outputQueue.put(events);
                    reportCollector.recordStationEventRowsEmitted(events);
                } else {
                    // We got a cancellation! We don't care about those
                }

            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();

                throw new IllegalStateException(
                        "Station event transformer interrupted", ex);
            }
        }
    }
}
