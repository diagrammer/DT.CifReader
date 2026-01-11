/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.scheduleorigin;

import diagrammer.tools.com.cifreader.cifrecord.scheduledest.ScheduleLocationDestinationRecord;
import diagrammer.tools.com.cifreader.cifrecord.scheduleevent.ScheduleLocationEventRecord;

/**
 *
 * Record Identity 2 A M value LO Location 8 X (xxxxxxxn) M LOCATION (TIPLOC +
 * Suffix) Scheduled Departure 5 X (nnnna) M SCHED-DEP-TIME. Format hhmm 24-hr
 * clock + optional ‘H’ = half-min Public Departure 4 N M* PUBLIC-DEP-TIME.
 * Format hhmm 24-hr clock Where public times are not applicable (e.g.: freight
 * schedules) ‘0000’ is sent. Platform 3 X O PLATFORM. See note (1) Line 3 X O
 * LINE. See note (2) Engineering Allowance 2 X (na) O ENG-ALLOW – See Appendix
 * A Pathing Allowance 2 X (na) O PATH-TIME– See Appendix A Activity 12 X M
 * ACTIVITY - 6 x 2– See Appendix A and note (3) Performance Allowance 2 X (na)
 * O PERFORM-ALLOW – See Appendix A Reserved field 3 X N/A Reserved for
 * downstream use (Thameslink) Spare 34
 *
 * @author supershaun
 */
public record ScheduleLocationOriginRecord(
        String RECORD,
        String LOCATION,
        String WTT_DEP,
        String PUB_DEP,
        String PLATFORM,
        String LINE,
        String ENG_ALLOWANCE,
        String PATH_ALLOWANCE,
        String ACTIVITY,
        String PERF_ALLOWANCE,
        String RESERVED,
        String SPARE) {
    
    public ScheduleLocationOriginRecord() {
        this("", "", "", "", "", "", "", "", "", "", "", "");
    }
}
