/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifbuilder.update;

import diagrammer.tools.com.cifreader.cifbuilder.CIFBuilder;
import diagrammer.tools.com.cifreader.cifrecord.CIFParser;
import diagrammer.tools.com.cifreader.cifrecord.cer.ChangeEnRouteParser;
import diagrammer.tools.com.cifreader.cifrecord.cer.ChangeEnRouteRecord;
import diagrammer.tools.com.cifreader.cifrecord.scheduleheaderextra.ScheduleHeaderExtraParser;
import diagrammer.tools.com.cifreader.cifrecord.scheduleheaderextra.ScheduleHeaderExtraRecord;
import diagrammer.tools.com.cifreader.cifrecord.scheduleheader.ScheduleHeaderParser;
import diagrammer.tools.com.cifreader.cifrecord.scheduleheader.ScheduleHeaderRecord;
import diagrammer.tools.com.cifreader.cifrecord.scheduledest.ScheduleLocationDestinationParser;
import diagrammer.tools.com.cifreader.cifrecord.scheduledest.ScheduleLocationDestinationRecord;
import diagrammer.tools.com.cifreader.cifrecord.scheduleintermediate.ScheduleLocationIntermediateParser;
import diagrammer.tools.com.cifreader.cifrecord.scheduleintermediate.ScheduleLocationIntermediateRecord;
import diagrammer.tools.com.cifreader.cifrecord.scheduleorigin.ScheduleLocationOriginParser;
import diagrammer.tools.com.cifreader.cifrecord.scheduleorigin.ScheduleLocationOriginRecord;
import diagrammer.tools.com.cifreader.cifrecord.composites.CIFBasicSchedule;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Reads a CIF file line by line and assembles CIFScheduleBasic objects
 *
 * @author supershaun
 */
public class UpdateScheduleBuilder implements CIFBuilder {

    private final BlockingQueue<CIFBasicSchedule> scheduleQueue;
    private final BlockingQueue<CIFBasicSchedule> deletedScheduleQueue;

    private final Map<String, CIFParser> parsers;

    private ScheduleHeaderRecord header;
    private ScheduleHeaderExtraRecord extraHeader;

    private ScheduleLocationOriginRecord originLoc;
    private List<ScheduleLocationIntermediateRecord> intermediateLocs;
    private List<ChangeEnRouteRecord> cers;
    private ScheduleLocationDestinationRecord destLoc;

    private List<CIFBasicSchedule> rejectedSchedules;

    private CIFBasicSchedule currentSchedule;

    private int schedulesProcessed = 0;

    public UpdateScheduleBuilder(BlockingQueue<CIFBasicSchedule> scheduleQueue, BlockingQueue<CIFBasicSchedule> deletedSchedulesQueue) {
        this.scheduleQueue = scheduleQueue;
        this.deletedScheduleQueue = deletedSchedulesQueue;
        this.parsers = new HashMap<>();
        this.intermediateLocs = new ArrayList<>();
        this.rejectedSchedules = new ArrayList<>();
        this.currentSchedule = null;

        this.parsers.put("BS", new ScheduleHeaderParser());
        this.parsers.put("BX", new ScheduleHeaderExtraParser());
        this.parsers.put("LO", new ScheduleLocationOriginParser());
        this.parsers.put("LI", new ScheduleLocationIntermediateParser());
        this.parsers.put("LT", new ScheduleLocationDestinationParser());
        this.parsers.put("CR", new ChangeEnRouteParser());
    }

    @Override
    public boolean addLine(String line) {
        String nextState = line.substring(0, 2);

        switch (nextState) {
            case ("BS") -> {
                header = (ScheduleHeaderRecord) parsers.get("BS").parse(line);

                // We have a cancellation - blank schedule will suffice.
                if (header.STP_INDICATOR().equals("C")) {
                    currentSchedule = new CIFBasicSchedule(header, 
                            new ScheduleHeaderExtraRecord(), 
                            new ScheduleLocationOriginRecord(), 
                            List.of(), 
                            new ScheduleLocationDestinationRecord(), 
                            List.of());
                }
                
                enqueueCurrentSchedule();
                resetBuilder();
            }

            case ("BX") ->
                extraHeader = (ScheduleHeaderExtraRecord) parsers.get("BX").parse(line);
            case ("LO") ->
                originLoc = (ScheduleLocationOriginRecord) parsers.get("LO").parse(line);
            case ("LT") -> {
                destLoc = (ScheduleLocationDestinationRecord) parsers.get("LT").parse(line);
                currentSchedule = new CIFBasicSchedule(header, extraHeader, originLoc, intermediateLocs, destLoc, cers);

                enqueueCurrentSchedule();
                resetBuilder();
            }

            case ("LI") ->
                intermediateLocs.add((ScheduleLocationIntermediateRecord) parsers.get("LI").parse(line));
            case ("CR") ->
                cers.add((ChangeEnRouteRecord) parsers.get("CR").parse(line));
            default -> {
                return false;
            }

        }

        return true;
    }

    @Override
    public Set<String> getParsers() {
        return parsers.keySet();
    }

    private void resetBuilder() {
        header = null;
        extraHeader = null;
        originLoc = null;
        intermediateLocs = new ArrayList<>();
        cers = new ArrayList<>();
        destLoc = null;
    }

    private void enqueueCurrentSchedule() {
        // Decide which queue to publish to
        var queue = scheduleQueue;

        // Are we deleting?
        if(currentSchedule.scheduleHeader().ACTION().equals("D")) {
            queue = deletedScheduleQueue; 
        }
        
        try {
            boolean scheduleOffer = queue.offer(currentSchedule, 500, TimeUnit.MILLISECONDS);

            if (!scheduleOffer) {
                rejectedSchedules.add(currentSchedule);
                //System.out.println("ScheduleBuilder::addLine - Schedule rejected!");
            } else {
                // Publish the schedule!
                schedulesProcessed++;
                if (schedulesProcessed % 1000 == 0) {
                    System.out.println(schedulesProcessed + " schedules published");
                }
            }
        } catch (InterruptedException ex) {
            Logger.getLogger(UpdateScheduleBuilder.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
}
