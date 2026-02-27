/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.serialisers;

import diagrammer.tools.com.cifreader.cifrecord.composites.CIFBasicSchedule;
import diagrammer.tools.com.cifreader.cifrecord.composites.PostgreSQLScheduleWithActionRecord;

import diagrammer.tools.com.util.daysrun.DaysRunUtil;

/**
 * Creates CSV records for PostgreSQL import.
 *
 * @author supershaun
 */
public class PostgreSQLScheduleWithActionCSVSerialiser implements Serialiser {

    private final JsonSerialiser jsonWriter;
    private final CSVSerialiser csvWriter;

    public PostgreSQLScheduleWithActionCSVSerialiser() {
        this.jsonWriter = new JsonSerialiser();
        this.csvWriter = new CSVSerialiser();
    }

    /**
     * Creates CSV records for PostgreSQL import.
     *
     * @param record
     * @return CSV string if successful, empty string otherwise
     */
    @Override
    public String write(Record record) {
        String jsonSchedule = jsonWriter.write(record);

        CIFBasicSchedule scheduleRecord = (CIFBasicSchedule) record;

        // Various nodes for populating Postgres schedule record
        var headerNode = scheduleRecord.scheduleHeader();
        var scheduleExtraNode = scheduleRecord.scheduleExtraRecord();
        var originNode = scheduleRecord.scheduleOrigin();
        var destNode = scheduleRecord.scheduleDest();
        var action = headerNode.ACTION();
        
        var uid = headerNode.TRAIN_UID();
        var wttid = headerNode.TRAIN_IDENTITY();
        var stpInd = headerNode.STP_INDICATOR().charAt(0);
        var startDate = headerNode.START_DATE();
        var endDate = headerNode.END_DATE();
        var toc = scheduleExtraNode.ATOC_CODE();
        var daysRun = DaysRunUtil.getDaysRun(headerNode.DAYS_RUN()).getIntValue().toString();
        var origin = originNode.LOCATION().trim();
        var dest = destNode.LOCATION().trim();
        var startTime = originNode.WTT_DEP();
        var endTime = destNode.WTT_ARR();

        var postgreSQLRecord = new PostgreSQLScheduleWithActionRecord(action,
                uid,
                wttid,
                stpInd,
                startDate,
                endDate,
                daysRun,
                toc,
                origin,
                dest,
                startTime,
                endTime,
                jsonSchedule);

        return csvWriter.write(postgreSQLRecord);
    }
}
