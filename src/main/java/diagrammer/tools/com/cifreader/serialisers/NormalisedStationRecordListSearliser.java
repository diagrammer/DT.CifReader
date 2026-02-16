/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.serialisers;

import diagrammer.tools.com.cifreader.cifrecord.composites.CIFBasicSchedule;
import diagrammer.tools.com.cifreader.cifrecord.composites.NormalisedStationEventRecord;
import diagrammer.tools.com.cifreader.cifrecord.scheduleintermediate.ScheduleLocationIntermediateRecord;

import java.util.ArrayList;
import java.util.List;

/**
 * Creates CSV records for PostgreSQL import.
 *
 * @author supershaun
 */
public class NormalisedStationRecordListSearliser implements Serialiser {

    /**
     * Creates CSV records for PostgreSQL import.
     *
     * @param record
     * @return CSV string if successful, empty string otherwise
     */
    @Override
    public List<NormalisedStationEventRecord> write(Record record) {
        CIFBasicSchedule scheduleRecord = (CIFBasicSchedule) record;

        // Various nodes for populating Postgres schedule record
        var headerNode = scheduleRecord.scheduleHeader();
        var originNode = scheduleRecord.scheduleOrigin();
        var destNode = scheduleRecord.scheduleDest();
        var intermediateNode = scheduleRecord.scheduleIntermediates();

        // Bits common to all (Composite foreign key)
        var uid = headerNode.TRAIN_UID();
        var stpInd = headerNode.STP_INDICATOR().charAt(0);
        var startDate = headerNode.START_DATE();

        // For the result
        List<NormalisedStationEventRecord> stationEvents = new ArrayList<>();

        // Origin Node
        var originRecord = new NormalisedStationEventRecord(
                uid,
                startDate,
                stpInd,
                1,
                originNode.LOCATION(),
                originNode.WTT_DEP(),
                originNode.PUB_DEP(),
                originNode.PLATFORM(),
                'O');

        stationEvents.add(originRecord);

        // Intermediate nodes
        int legNo = 2;

        for (int i = 0; i < intermediateNode.size(); i++) {
            ScheduleLocationIntermediateRecord t = intermediateNode.get(i);

            if (!t.WTT_PASS().isBlank()) {
                var passRecord = new NormalisedStationEventRecord(
                        uid,
                        startDate,
                        stpInd,
                        legNo,
                        t.LOCATION(),
                        t.WTT_PASS().trim(),
                        "",
                        t.PLATFORM().trim(),
                        'P');

                legNo++;
                
                stationEvents.add(passRecord);
            } else {
                var arrRecord = new NormalisedStationEventRecord(
                        uid,
                        startDate,
                        stpInd,
                        legNo,
                        t.LOCATION(),
                        t.WTT_ARR().trim(),
                        "",
                        t.PLATFORM().trim(),
                        'A');

                legNo++;
                
                stationEvents.add(arrRecord);
                
                var depRecord = new NormalisedStationEventRecord(
                        uid,
                        startDate,
                        stpInd,
                        legNo,
                        t.LOCATION(),
                        t.WTT_DEP().trim(),
                        "",
                        t.PLATFORM().trim(),
                        'D');

                legNo++;
                
                stationEvents.add(depRecord);
            }
        }

        // Destination nodes
        var destinationRecord = new NormalisedStationEventRecord(uid,
                startDate,
                stpInd,
                ++legNo,
                destNode.LOCATION().trim(),
                destNode.WTT_ARR().trim(),
                destNode.PUB_ARR().trim(),
                destNode.PLATFORM().trim(),
                'T');

        stationEvents.add(destinationRecord);

        return stationEvents;
    }
}
