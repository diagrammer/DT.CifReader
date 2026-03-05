/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.serialisers;

import diagrammer.tools.com.cifreader.cifrecord.composites.CIFBasicSchedule;

/**
 * Creates CSV records for PostgreSQL import.
 *
 * @author supershaun
 */
public class PostgreSQLDeleteScheduleSerialiser implements Serialiser {
    /**
     * Creates CSV records for PostgreSQL import.
     *
     * @param record
     * @return CSV string if successful, empty string otherwise
     */
    @Override
    public String write(Record record) {
        CIFBasicSchedule scheduleRecord = (CIFBasicSchedule) record;

        // Various nodes for populating Postgres schedule record
        var h = scheduleRecord.scheduleHeader();
        // action, uid, stp_ind, start_date
        return String.join(",",
            h.ACTION(),
            h.TRAIN_UID(),
            h.STP_INDICATOR(),
            h.START_DATE()) + "\r\n";
    }
}
