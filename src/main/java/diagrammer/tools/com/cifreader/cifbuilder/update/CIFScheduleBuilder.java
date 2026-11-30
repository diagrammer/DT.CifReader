/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifbuilder.update;

import diagrammer.tools.com.cifreader.cifbuilder.CIFBuilder;
import diagrammer.tools.com.cifreader.cifbuilder.DeprecatedScheduleBuilder;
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
public class CIFScheduleBuilder implements CIFBuilder {

    private final List<BlockingQueue<CIFBasicSchedule>> scheduleQueues;
    private final BlockingQueue<CIFBasicSchedule> deletedSchedules;
    private final Map<BlockingQueue<CIFBasicSchedule>, List<CIFBasicSchedule>> rejectedSchedules;

    private final Map<String, CIFParser> parsers;

    // Live Schedule Building State
    private ScheduleHeaderRecord header;
    private ScheduleHeaderExtraRecord extraHeader;

    private ScheduleLocationOriginRecord originLoc;
    private List<ScheduleLocationIntermediateRecord> intermediateLocs;
    private List<ChangeEnRouteRecord> cers;
    private ScheduleLocationDestinationRecord destLoc;

    private final ImportReportCollector reportCollector;

    private final List<String> rejectedLines;

    private CIFBasicSchedule currentSchedule;
    private boolean skippingSchedule;

    private int schedulesPublishedCount = 0;
    private int rejectedScheduleCount = 0;

    public CIFScheduleBuilder(List<BlockingQueue<CIFBasicSchedule>> scheduleQueues, BlockingQueue<CIFBasicSchedule> deletedSchedules, ImportReportCollector reportCollector) {
        this.scheduleQueues = scheduleQueues;
        this.deletedSchedules = deletedSchedules;
        this.parsers = new HashMap<>();
        this.intermediateLocs = new ArrayList<>();
        this.rejectedSchedules = new HashMap<>();
        this.rejectedLines = new ArrayList<>();
        this.cers = new ArrayList<>();
        this.reportCollector = reportCollector;
        this.currentSchedule = null;
        this.skippingSchedule = false;

        this.parsers.put("BS", new ScheduleHeaderParser());
        this.parsers.put("BX", new ScheduleHeaderExtraParser());
        this.parsers.put("LO", new ScheduleLocationOriginParser());
        this.parsers.put("LI", new ScheduleLocationIntermediateParser());
        this.parsers.put("LT", new ScheduleLocationDestinationParser());
        this.parsers.put("CR", new ChangeEnRouteParser());

        for (var queue : scheduleQueues) {
            rejectedSchedules.put(queue, new ArrayList<>());
        }

        rejectedSchedules.put(this.deletedSchedules, new ArrayList<>());
    }

    public CIFScheduleBuilder(List<BlockingQueue<CIFBasicSchedule>> scheduleQueues, BlockingQueue<CIFBasicSchedule> deletedSchedules) {
        this(scheduleQueues, deletedSchedules, new ImportReportCollector("", ""));
    }

    @Override
    public boolean addLine(String line) {
        String nextState = line.substring(0, 2);

        if (skippingSchedule && !"BS".equals(nextState)) {
            // Just incase we happened across a dud line
            return true;
        }

        if ("BS".equals(nextState)) {
            // Let's start again collecting schedule lines again
            skippingSchedule = false;
        }

        switch (nextState) {
            case ("BS") -> {
                header = (ScheduleHeaderRecord) parsers.get("BS").parse(line);

                if (header == null) {
                    rejectScheduleLine(nextState, line);
                    return true;
                }

                if (header.ACTION().equals("D")) {
                    currentSchedule = new CIFBasicSchedule(header,
                            new ScheduleHeaderExtraRecord(),
                            new ScheduleLocationOriginRecord(),
                            List.of(),
                            new ScheduleLocationDestinationRecord(),
                            List.of());

                    enqueueDeletedSchedule();
                    resetBuilder();

                    return true;
                } else if (header.STP_INDICATOR().equals("C")) {
                    currentSchedule = new CIFBasicSchedule(header,
                            new ScheduleHeaderExtraRecord(),
                            new ScheduleLocationOriginRecord(),
                            List.of(),
                            new ScheduleLocationDestinationRecord(),
                            List.of());

                    enqueueCurrentSchedule();
                    resetBuilder();

                    return true;
                }
            }
            case ("BX") -> {
                extraHeader = (ScheduleHeaderExtraRecord) parsers.get("BX").parse(line);

                if (extraHeader == null) {
                    rejectScheduleLine(nextState, line);

                    return true;
                }
            }
            case ("LO") -> {
                originLoc = (ScheduleLocationOriginRecord) parsers.get("LO").parse(line);

                if (originLoc == null) {
                    rejectScheduleLine(nextState, line);

                    return true;
                }
            }
            case ("LT") -> {
                destLoc = (ScheduleLocationDestinationRecord) parsers.get("LT").parse(line);

                if (destLoc == null) {
                    rejectScheduleLine(nextState, line);

                    return true;
                } else {
                    currentSchedule = new CIFBasicSchedule(header, extraHeader, originLoc, intermediateLocs, destLoc, cers);
                    enqueueCurrentSchedule();
                    resetBuilder();

                    return true;
                }
            }

            case ("LI") -> {
                ScheduleLocationIntermediateRecord intermediateRecord = (ScheduleLocationIntermediateRecord) parsers.get("LI").parse(line);

                if (intermediateRecord == null) {
                    rejectScheduleLine(nextState, line);
                    return true;
                }

                intermediateLocs.add(intermediateRecord);
            }
            case ("CR") -> {
                ChangeEnRouteRecord cerRecord = (ChangeEnRouteRecord) parsers.get("CR").parse(line);

                if (cerRecord == null) {
                    rejectScheduleLine(nextState, line);
                    return true;
                }

                cers.add(cerRecord);
            }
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
        header = new ScheduleHeaderRecord();
        extraHeader = new ScheduleHeaderExtraRecord();
        originLoc = new ScheduleLocationOriginRecord();
        intermediateLocs = new ArrayList<>();
        cers = new ArrayList<>();
        destLoc = new ScheduleLocationDestinationRecord();
    }

    private void enqueueCurrentSchedule() {
        for (BlockingQueue<CIFBasicSchedule> scheduleQueue : scheduleQueues) {
            try {
                boolean scheduleOffer = scheduleQueue.offer(currentSchedule, 500, TimeUnit.MILLISECONDS);

                if (!scheduleOffer) {
                    rejectedSchedules.get(scheduleQueue).add(currentSchedule);
                    rejectedScheduleCount++;
                } else {
                    // Schedule was published!
                    schedulesPublishedCount++;
                    reportCollector.recordScheduleSeen(currentSchedule);
                }
            } catch (InterruptedException ex) {
                Logger.getLogger(DeprecatedScheduleBuilder.class.getName()).log(Level.SEVERE, null, ex);
                Thread.currentThread().interrupt();
            }
        }
    }

    private void enqueueDeletedSchedule() {
        try {
            boolean scheduleOffer = deletedSchedules.offer(currentSchedule, 500, TimeUnit.MILLISECONDS);

            if (!scheduleOffer) {
                rejectedSchedules.get(deletedSchedules).add(currentSchedule);
            } else {
                // Schedule was published!
                schedulesPublishedCount++;
                reportCollector.recordScheduleSeen(currentSchedule);
            }
        } catch (InterruptedException ex) {
            Logger.getLogger(DeprecatedScheduleBuilder.class.getName()).log(Level.SEVERE, null, ex);
            Thread.currentThread().interrupt();
        }
    }

    private void rejectScheduleLine(String nextState, String line) {
        skippingSchedule = true;
        rejectedScheduleCount++;
        rejectedLines.add(line);
        resetBuilder();
    }
}
