/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifbuilder;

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
import diagrammer.tools.com.cifreader.reports.ImportReportCollector;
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
 * Reads a CIF file line by line and assembles CIFScheduleBasic objects.
 *
 * In the enqueueCurrentSchedule() method, this skips bus schedules (identified
 * by BR and BS with their train category).
 *
 * @author supershaun
 */
@Deprecated
public class DeprecatedScheduleBuilder implements CIFBuilder {

    private final List<BlockingQueue<CIFBasicSchedule>> scheduleQueues;

    private final Map<String, CIFParser> parsers;

    // Live Schedule Building State
    private ScheduleHeaderRecord header;
    private ScheduleHeaderExtraRecord extraHeader;

    private ScheduleLocationOriginRecord originLoc;
    private List<ScheduleLocationIntermediateRecord> intermediateLocs;
    private List<ChangeEnRouteRecord> cers;
    private ScheduleLocationDestinationRecord destLoc;

    private Map<BlockingQueue<CIFBasicSchedule>, List<CIFBasicSchedule>> rejectedSchedules;
    private CIFBasicSchedule currentSchedule;
    
    private ImportReportCollector reportCollector;

    private int schedulesPublished = 0;

    public DeprecatedScheduleBuilder(List<BlockingQueue<CIFBasicSchedule>> scheduleQueues, ImportReportCollector collector) {
        this.reportCollector = collector;
        this.scheduleQueues = scheduleQueues;
        this.parsers = new HashMap<>();
        this.intermediateLocs = new ArrayList<>();
        this.rejectedSchedules = new HashMap<>();
        this.cers = new ArrayList<>(); // Forgot to initialise this!!
        this.currentSchedule = null;

        this.parsers.put("BS", new ScheduleHeaderParser());
        this.parsers.put("BX", new ScheduleHeaderExtraParser());
        this.parsers.put("LO", new ScheduleLocationOriginParser());
        this.parsers.put("LI", new ScheduleLocationIntermediateParser());
        this.parsers.put("LT", new ScheduleLocationDestinationParser());
        this.parsers.put("CR", new ChangeEnRouteParser());

        for (BlockingQueue<CIFBasicSchedule> queue : scheduleQueues) {
            this.rejectedSchedules.put(queue, new ArrayList<>());
        }
    }

    @Override
    public boolean addLine(String line) {
        String nextState = line.substring(0, 2);

        switch (nextState) {
            case ("BS") -> {
                header = (ScheduleHeaderRecord) parsers.get("BS").parse(line);

                // We have a cancellation - blank schedule will suffice, containing only the uid, startdate, enddate, daysrun and stpIndicator
                if (header.STP_INDICATOR().equals("C")) {
                    currentSchedule = new CIFBasicSchedule(header,
                            new ScheduleHeaderExtraRecord(),
                            new ScheduleLocationOriginRecord(),
                            List.of(),
                            new ScheduleLocationDestinationRecord(),
                            List.of());

                    enqueueCurrentSchedule();
                    resetBuilder();
                }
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
         for (BlockingQueue<CIFBasicSchedule> scheduleQueue : scheduleQueues) {
            try {
                boolean scheduleOffer = scheduleQueue.offer(currentSchedule, 500, TimeUnit.MILLISECONDS);

                if (!scheduleOffer) {
                    rejectedSchedules.get(scheduleQueue).add(currentSchedule);
                } else {
                    // Schedule was published!
                    schedulesPublished++;
                    reportCollector.recordScheduleSeen(currentSchedule);
                }
            } catch (InterruptedException ex) {
                Logger.getLogger(DeprecatedScheduleBuilder.class.getName()).log(Level.SEVERE, null, ex);
            }

        }
    }
}