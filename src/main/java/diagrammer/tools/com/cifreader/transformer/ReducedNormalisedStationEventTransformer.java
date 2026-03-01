/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.transformer;

import diagrammer.tools.com.cifreader.router.FullImportRouter;
import diagrammer.tools.com.cifreader.cifrecord.composites.CIFBasicSchedule;
import diagrammer.tools.com.cifreader.cifrecord.composites.ReducedNormalisedStationEventRecord;
import diagrammer.tools.com.cifreader.serialisers.ReducedNormalisedStationRecordListSearliser;
import diagrammer.tools.com.cifreader.serialisers.Serialiser;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 *
 * @author supershaun
 */
public class ReducedNormalisedStationEventTransformer implements Runnable {

    private final BlockingQueue<CIFBasicSchedule> scheduleQueue;
    private final BlockingQueue<List<ReducedNormalisedStationEventRecord>> outputQueue;
    private final Serialiser<List<ReducedNormalisedStationEventRecord>> serialiser;

    public final List<List<ReducedNormalisedStationEventRecord>> rejectedOfferings;

    public ReducedNormalisedStationEventTransformer(BlockingQueue<CIFBasicSchedule> scheduleQueue, BlockingQueue<List<ReducedNormalisedStationEventRecord>> outputQueue) {
        this.scheduleQueue = scheduleQueue;
        this.outputQueue = outputQueue;
        this.serialiser = new ReducedNormalisedStationRecordListSearliser();
        this.rejectedOfferings = new ArrayList<>();
    }

    @Override
    public void run() {
        System.out.println(Thread.currentThread().getName() + " Now running");

        // Start the loop!
        CIFBasicSchedule currentSchedule;
        Integer inputAttempt = 0;

        while (inputAttempt < 3) {
            try {
                currentSchedule = scheduleQueue.poll(500, TimeUnit.MILLISECONDS);

                if (currentSchedule == null) {
                    // We got nothing - let's go around again!
                    inputAttempt++;
                } else {
                    if (!currentSchedule.scheduleHeader().STP_INDICATOR().equals("C")) {
                        List<ReducedNormalisedStationEventRecord> events = serialiser.write(currentSchedule);
                        boolean offer = outputQueue.offer(events, 500, TimeUnit.MILLISECONDS);

                        if (!offer) {
                            rejectedOfferings.add(events);
                        }
                    } else {
                        // We got a cancellation! We don't care about those
                    }
                }
            } catch (InterruptedException ex) {
                System.getLogger(FullImportRouter.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
            }
        }

        System.out.println(Thread.currentThread().getName() + " finished up");
    }
}
