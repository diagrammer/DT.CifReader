/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.serialisers;

import diagrammer.tools.com.cifreader.cifrecord.composites.CIFBasicSchedule;
import diagrammer.tools.com.cifreader.cifrecord.composites.ReducedNormalisedStationEventRecord;
import diagrammer.tools.com.cifreader.cifrecord.scheduleintermediate.ScheduleLocationIntermediateRecord;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import java.util.ArrayList;
import java.util.List;

/**
 * Creates CSV records for PostgreSQL import.
 *
 * @author supershaun
 */
public class ReducedNormalisedStationRecordListSearliser implements Serialiser {

    /**
     * Creates CSV records for PostgreSQL import.
     *
     * @param record
     * @return CSV string if successful, empty string otherwise
     */
    // Building state
    private LocalTime previousEventTime = LocalTime.of(0, 0, 0);
    private LocalTime currentEventTime = LocalTime.of(0, 0, 0);
    private int dayOffset = 0;

    @Override
    public List<ReducedNormalisedStationEventRecord> write(Record record) {
        dayOffset = 0;
        
        CIFBasicSchedule scheduleRecord = (CIFBasicSchedule) record;

        // Various nodes for populating Postgres schedule record
        var headerNode = scheduleRecord.scheduleHeader();
        var originNode = scheduleRecord.scheduleOrigin();
        var destNode = scheduleRecord.scheduleDest();
        var intermediateNodes = scheduleRecord.scheduleIntermediates();

        // For the result
        List<ReducedNormalisedStationEventRecord> stationEvents = new ArrayList<>();

        // Origin Node
        var originRecord = new ReducedNormalisedStationEventRecord(
                headerNode.TRAIN_UID(),
                headerNode.STP_INDICATOR(),
                headerNode.START_DATE(),
                1,
                dayOffset,
                originNode.LOCATION(),
                originNode.WTT_DEP(),
                originNode.PUB_DEP(),
                originNode.PLATFORM(),
                'O',
                allowanceStringToSeconds(originNode.PATH_ALLOWANCE()),
                allowanceStringToSeconds(originNode.ENG_ALLOWANCE()),
                0,
                allowanceStringToSeconds(originNode.PERF_ALLOWANCE()));

        previousEventTime = LocalTime.parse(originNode.WTT_DEP(), DateTimeFormatter.ISO_TIME);
        currentEventTime = LocalTime.parse(originNode.WTT_DEP(), DateTimeFormatter.ISO_TIME);

        stationEvents.add(originRecord);

        // Intermediate nodes
        int legNo = 2;

        for (int i = 0; i < intermediateNodes.size(); i++) {
            ScheduleLocationIntermediateRecord currentRecord = intermediateNodes.get(i);

            if (!currentRecord.WTT_PASS().isBlank()) {
                eventPassesMidnight(currentRecord.WTT_PASS());

                ReducedNormalisedStationEventRecord passRecord = new ReducedNormalisedStationEventRecord(
                        headerNode.TRAIN_UID(),
                        headerNode.STP_INDICATOR(),
                        headerNode.START_DATE(),
                        legNo,
                        dayOffset,
                        currentRecord.LOCATION(),
                        currentRecord.WTT_PASS().trim(),
                        "",
                        currentRecord.PLATFORM().trim(),
                        'P',
                        allowanceStringToSeconds(currentRecord.PATHING_ALLOWANCE()),
                        allowanceStringToSeconds(currentRecord.ENG_ALLOWANCE()),
                        0,
                        allowanceStringToSeconds(currentRecord.PERF_ALLOWANCE()));

                legNo++;

                stationEvents.add(passRecord);
            } else {
                eventPassesMidnight(currentRecord.WTT_ARR());

                var arrRecord = new ReducedNormalisedStationEventRecord(headerNode.TRAIN_UID(),
                        headerNode.STP_INDICATOR(),
                        headerNode.START_DATE(),
                        legNo,
                        dayOffset,
                        currentRecord.LOCATION(),
                        currentRecord.WTT_ARR().trim(),
                        "",
                        currentRecord.PLATFORM().trim(),
                        'A',
                        allowanceStringToSeconds(currentRecord.PATHING_ALLOWANCE()),
                        allowanceStringToSeconds(currentRecord.ENG_ALLOWANCE()),
                        0,
                        allowanceStringToSeconds(currentRecord.PERF_ALLOWANCE()));

                legNo++;

                stationEvents.add(arrRecord);

                eventPassesMidnight(currentRecord.WTT_DEP());

                var depRecord = new ReducedNormalisedStationEventRecord(
                        headerNode.TRAIN_UID(),
                        headerNode.STP_INDICATOR(),
                        headerNode.START_DATE(),
                        legNo,
                        dayOffset,
                        currentRecord.LOCATION(),
                        currentRecord.WTT_DEP().trim(),
                        "",
                        currentRecord.PLATFORM().trim(),
                        'D',
                        allowanceStringToSeconds(currentRecord.PATHING_ALLOWANCE()),
                        allowanceStringToSeconds(currentRecord.ENG_ALLOWANCE()),
                        0,
                        allowanceStringToSeconds(currentRecord.PERF_ALLOWANCE()));

                legNo++;

                stationEvents.add(depRecord);
            }
        }

        // Destination nodes
        eventPassesMidnight(destNode.WTT_ARR());

        var destinationRecord = new ReducedNormalisedStationEventRecord(
                headerNode.TRAIN_UID(),
                headerNode.STP_INDICATOR(),
                headerNode.START_DATE(),
                ++legNo,
                dayOffset,
                destNode.LOCATION().trim(),
                destNode.WTT_ARR().trim(),
                destNode.PUB_ARR().trim(),
                destNode.PLATFORM().trim(),
                'T',
                0,
                0,
                0,
                0);

        stationEvents.add(destinationRecord);

        return stationEvents;
    }

    private void eventPassesMidnight(String eventTimeString) {
        previousEventTime = currentEventTime;
        currentEventTime = LocalTime.parse(eventTimeString, DateTimeFormatter.ISO_TIME);

        if (currentEventTime.isBefore(previousEventTime)) {
            dayOffset++;
        }
    }

    private int allowanceStringToSeconds(String allowance) {
        if (allowance.trim().isEmpty()) {
            return 0;
        }
        
        if (allowance.trim().equals("H")) {
            return 30;
        }

        if (!allowance.trim().contains("H")) {
            return Integer.parseInt(allowance.trim()) * 60;
        } else {
            return (Integer.parseInt(allowance.trim().substring(0, allowance.length() - 1)) * 60) + 30;
        }
    }
}
