/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.composites;

import diagrammer.tools.com.cifreader.cifrecord.cer.ChangeEnRouteRecord;
import diagrammer.tools.com.cifreader.cifrecord.scheduleheaderextra.ScheduleHeaderExtraRecord;
import diagrammer.tools.com.cifreader.cifrecord.scheduleheader.ScheduleHeaderRecord;
import diagrammer.tools.com.cifreader.cifrecord.scheduleevent.ScheduleLocationEventRecord;
import java.util.List;

/**
 *
 * @author supershaun
 */
public record EventBasedCIFBasicSchedule(ScheduleHeaderRecord scheduleHeader,
        ScheduleHeaderExtraRecord scheduleExtraRecord,
        List<ScheduleLocationEventRecord> scheduleEventRecords,
        List<ChangeEnRouteRecord> cers) {
    
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();

        sb.append(scheduleHeader);
        sb.append("\r\n");
        sb.append(scheduleExtraRecord);
        sb.append("\r\n");

        for (ScheduleLocationEventRecord record : scheduleEventRecords) {
            sb.append("\r\n");
            sb.append(record);
        }

        return sb.toString();
    }

}
