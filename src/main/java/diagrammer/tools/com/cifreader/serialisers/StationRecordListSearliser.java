/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.serialisers;

import diagrammer.tools.com.cifreader.cifrecord.composites.CIFBasicSchedule;
import diagrammer.tools.com.cifreader.cifrecord.composites.CIFStationEventRecord;
import diagrammer.tools.com.cifreader.cifrecord.scheduleintermediate.ScheduleLocationIntermediateRecord;

import java.util.ArrayList;
import java.util.List;

/**
 * Creates CSV records for PostgreSQL import.
 *
 * @author supershaun
 */
public class StationRecordListSearliser implements Serialiser {

    /**
     * Creates CSV records for PostgreSQL import.
     *
     * @param record
     * @return CSV string if successful, empty string otherwise
     */
    @Override
    public List<CIFStationEventRecord> write(Record record) {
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
        List<CIFStationEventRecord> stationEvents = new ArrayList<>();

        // Origin Node
        var originRecord = new CIFStationEventRecord(
                uid,
                startDate,
                stpInd,
                1,
                originNode.LOCATION(),
                "",
                originNode.WTT_DEP().trim(),
                "",
                originNode.PLATFORM().trim(),
                'O');
        
        stationEvents.add(originRecord);

        // Intermediate nodes
        for(int i = 0; i < intermediateNode.size(); i++) {
            ScheduleLocationIntermediateRecord t = intermediateNode.get(i);
            
            var intermediateRecord = new CIFStationEventRecord(
                                uid,
                                startDate,
                                stpInd,
                                i + 2,
                                t.LOCATION(),
                                t.WTT_ARR().trim(),
                                t.WTT_DEP().trim(),
                                t.WTT_PASS().trim(),
                                t.PLATFORM().trim(),
                                t.WTT_PASS().isBlank() ? 'D' : 'P');
            
            stationEvents.add(intermediateRecord);
        }

        // Destination nodes        
        var destinationRecord = new CIFStationEventRecord(
                uid,
                startDate,
                stpInd,
                intermediateNode.size() + 2,
                destNode.LOCATION(),
                destNode.WTT_ARR().trim(),
                "",
                "",
                destNode.PLATFORM().trim(),
                'T');

        stationEvents.add(destinationRecord);
        
        return stationEvents;
    }
}
