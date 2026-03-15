/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.composites;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.opencsv.bean.CsvIgnore;
import diagrammer.tools.com.cifreader.cifrecord.cer.ChangeEnRouteRecord;
import diagrammer.tools.com.cifreader.cifrecord.scheduleheaderextra.ScheduleHeaderExtraRecord;
import diagrammer.tools.com.cifreader.cifrecord.scheduleheader.ScheduleHeaderRecord;
import diagrammer.tools.com.cifreader.cifrecord.scheduledest.ScheduleLocationDestinationRecord;
import diagrammer.tools.com.cifreader.cifrecord.scheduleintermediate.ScheduleLocationIntermediateRecord;
import diagrammer.tools.com.cifreader.cifrecord.scheduleorigin.ScheduleLocationOriginRecord;
import java.util.List;

/**
 *
 * @author supershaun
 */
@JsonAutoDetect(
    fieldVisibility = JsonAutoDetect.Visibility.ANY,
    getterVisibility = JsonAutoDetect.Visibility.NONE,
    isGetterVisibility = JsonAutoDetect.Visibility.NONE
)
public record CIFBasicSchedule(ScheduleHeaderRecord scheduleHeader,
        ScheduleHeaderExtraRecord scheduleExtraRecord,
        ScheduleLocationOriginRecord scheduleOrigin,
        List<ScheduleLocationIntermediateRecord> scheduleIntermediates,
        ScheduleLocationDestinationRecord scheduleDest,
        List<ChangeEnRouteRecord> cers) {
    @CsvIgnore
    public static CIFBasicSchedule POISON_PILL = new CIFBasicSchedule(null, null, null, null, null, null);
    
    public boolean isPoisonPill() {
        return this == POISON_PILL;
    }
    
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();

        sb.append(scheduleHeader);
        sb.append("\r\n");
        sb.append(scheduleExtraRecord);
        sb.append("\r\n");
        sb.append(scheduleOrigin == null ? "" : scheduleOrigin);

        for (ScheduleLocationIntermediateRecord record : scheduleIntermediates) {
            sb.append("\r\n");
            sb.append(record);
        }
        sb.append("\r\n");
        sb.append(scheduleDest == null ? "" : scheduleDest);

        return sb.toString();
    }

}
