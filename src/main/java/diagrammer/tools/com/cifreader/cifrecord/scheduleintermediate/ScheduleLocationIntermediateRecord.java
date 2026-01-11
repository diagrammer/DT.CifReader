/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.scheduleintermediate;

import diagrammer.tools.com.cifreader.cifrecord.scheduledest.ScheduleLocationDestinationRecord;
import diagrammer.tools.com.cifreader.cifrecord.scheduleevent.ScheduleLocationEventRecord;
import java.util.List;

/**
 *
 * Record Identity 2 A M value LI Location 8 X (xxxxxxxn) M LOCATION (TIPLOC +
 * Suffix) Scheduled Arrival 5 X (nnnna) O SCHED-ARR-TIME. Format hhmm 24-hr
 * clock + optional ‘H’ = half-min. A LI record must have either Scheduled
 * Arrival and Departure, or Scheduled Pass times. Scheduled Departure 5 X
 * (nnnna) O SCHED-DEP-TIME. Format hhmm 24-hr clock + optional ‘H’ = half-min.
 * A LI record must have either Scheduled Arrival and Departure, or Scheduled
 * Pass times. Scheduled Pass 5 X (nnnna) O SCHED-PASS-TIME. Format hhmm 24-hr
 * clock + optional ‘H’ = half-min A LI record must have either Scheduled
 * Arrival and Departure, or Scheduled Pass times. Public Arrival 4 N M
 * PUBLIC-ARR-TIME. Format hhmm 24-hr clock Where public times are not
 * applicable (e.g.: freight schedules) or where a pass time has been specified,
 * ‘0000’ is sent. Public Departure 4 N M PUBLIC-DEP-TIME. Format hhmm 24-hr
 * clock Where public times are not applicable (e.g.: freight schedules) or
 * where a pass time has been specified, ‘0000’ is sent. Public Departure 4 N M
 * PUBLIC-ARR-TIME. Format hhmm 24-hr clock Where public times are not
 * applicable (e.g.: freight schedules) or where a pass time has been specified,
 * ‘0000’ is sent. Public Departure 4 N M PUBLIC-DEP-TIME. Format hhmm 24-hr
 * clock Where public times are not applicable (e.g.: freight schedules) or
 * where a pass time has been specified, ‘0000’ is sent. Platform 3 X O PLATFORM
 * – See note Line 3 X O LINE– See notes (2) and (4) Path 3 X O PATH– See notes
 * (3) and (4) Activity 12 X O ACTIVITY - 6x2. See Appendix A. When Scheduled
 * Departure is populated, at least one Activity will be present. Engineering
 * Allowance 2 X (na) O ENG-ALLOW – See Appendix A Pathing Allowance 2 X (na) O
 * PATH-TIME – See Appendix A Performance Allowance 2 X (na) O PERFORM-ALLOW –
 * See Appendix A Reserved field 5 X N/A Reserved for downstream use
 * (Thameslink) Spare 15
 *
 * @author supershaun
 */
public record ScheduleLocationIntermediateRecord(
        String RECORD,
        String LOCATION,
        String WTT_ARR,
        String WTT_DEP,
        String WTT_PASS,
        String PUB_ARR,
        String PUB_DEP,
        String PLATFORM,
        String LINE,
        String PATH,
        String ACTIVITY,
        String ENG_ALLOWANCE,
        String PATHING_ALLOWANCE,
        String PERF_ALLOWANCE,
        String RESERVED,
        String SPARE
        ) {

    public ScheduleLocationIntermediateRecord() {
        this("", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "");
    }
}
