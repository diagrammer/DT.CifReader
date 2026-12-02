/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.scheduleintermediate;

import java.util.List;
import java.util.Map;

import diagrammer.tools.com.cifreader.cifrecord.AbstractFixedWidthParser;
import diagrammer.tools.com.cifreader.cifrecord.FieldDefinition;

/**
 * 
 *       Record Identity         2 A M value LI
 *       Location                8 X (xxxxxxxn)  M LOCATION (TIPLOC + Suffix) 
 *       Scheduled Arrival       5 X (nnnna)     O SCHED-ARR-TIME. Format hhmm 24-hr clock + optional ‘H’ = half-min. A LI record must have either Scheduled Arrival and Departure, or Scheduled Pass times.
 *       Scheduled Departure     5 X (nnnna)     O SCHED-DEP-TIME. Format hhmm 24-hr clock + optional ‘H’ = half-min. A LI record must have either Scheduled Arrival and Departure, or Scheduled Pass times.
 *       Scheduled Pass          5 X (nnnna)     O SCHED-PASS-TIME. Format hhmm 24-hr clock + optional ‘H’ = half-min A LI record must have either Scheduled Arrival and Departure, or Scheduled Pass times.
 *       Public Arrival          4 N M PUBLIC-ARR-TIME. Format hhmm 24-hr clock Where public times are not applicable (e.g.: freight schedules) or where a pass time has been specified, ‘0000’ is sent. Public Departure 4 N M PUBLIC-DEP-TIME. Format hhmm 24-hr clock Where public times are not applicable (e.g.: freight schedules) or where a pass time has been specified, ‘0000’ is sent.
 *       Public Departure        4 N M PUBLIC-ARR-TIME. Format hhmm 24-hr clock Where public times are not applicable (e.g.: freight schedules) or where a pass time has been specified, ‘0000’ is sent. Public Departure 4 N M PUBLIC-DEP-TIME. Format hhmm 24-hr clock Where public times are not applicable (e.g.: freight schedules) or where a pass time has been specified, ‘0000’ is sent.
 *       Platform                3 X O PLATFORM – See note 
 *       Line                    3 X O LINE– See notes (2) and (4)
 *       Path                    3 X O PATH– See notes (3) and (4)
 *       Activity                12 X O ACTIVITY - 6x2. See Appendix A. When Scheduled Departure is populated, at least one Activity will be present.
 *       Engineering Allowance   2 X (na) O ENG-ALLOW – See Appendix A
 *       Pathing Allowance       2 X (na) O PATH-TIME – See Appendix A
 *       Performance Allowance   2 X (na) O PERFORM-ALLOW – See Appendix A
 *       Reserved field          5 X N/A Reserved for downstream use (Thameslink)
 *       Spare                   15
 * @author supershaun
 */
public class ScheduleLocationIntermediateParser extends
        AbstractFixedWidthParser<ScheduleLocationIntermediateEnum, ScheduleLocationIntermediateRecord> {

    private static final List<FieldDefinition<ScheduleLocationIntermediateEnum>> FIELDS =
            List.of(
                    new FieldDefinition<>(ScheduleLocationIntermediateEnum.RECORD, 2),
                    new FieldDefinition<>(ScheduleLocationIntermediateEnum.LOCATION, 8),
                    new FieldDefinition<>(ScheduleLocationIntermediateEnum.WTT_ARR, 5),
                    new FieldDefinition<>(ScheduleLocationIntermediateEnum.WTT_DEP, 5),
                    new FieldDefinition<>(ScheduleLocationIntermediateEnum.WTT_PASS, 5),
                    new FieldDefinition<>(ScheduleLocationIntermediateEnum.PUB_ARR, 4),
                    new FieldDefinition<>(ScheduleLocationIntermediateEnum.PUB_DEP, 4),
                    new FieldDefinition<>(ScheduleLocationIntermediateEnum.PLATFORM, 3),
                    new FieldDefinition<>(ScheduleLocationIntermediateEnum.LINE, 3),
                    new FieldDefinition<>(ScheduleLocationIntermediateEnum.PATH, 3),
                    new FieldDefinition<>(ScheduleLocationIntermediateEnum.ACTIVITY, 12),
                    new FieldDefinition<>(ScheduleLocationIntermediateEnum.ENG_ALLOWANCE, 2),
                    new FieldDefinition<>(ScheduleLocationIntermediateEnum.PATHING_ALLOWANCE, 2),
                    new FieldDefinition<>(ScheduleLocationIntermediateEnum.PERF_ALLOWANCE, 2),
                    new FieldDefinition<>(ScheduleLocationIntermediateEnum.RESERVED, 5),
                    new FieldDefinition<>(ScheduleLocationIntermediateEnum.SPARE, 15)
            );

    public ScheduleLocationIntermediateParser() {
        super(FIELDS, true);
    }

    @Override
    protected ScheduleLocationIntermediateRecord buildRecord(
            Map<ScheduleLocationIntermediateEnum, String> fieldValues) {
        return new ScheduleLocationIntermediateRecord(
                fieldValues.get(ScheduleLocationIntermediateEnum.RECORD),
                parseTiplocString(fieldValues.get(ScheduleLocationIntermediateEnum.LOCATION)),
                parseTimeString(fieldValues.get(ScheduleLocationIntermediateEnum.WTT_ARR)),
                parseTimeString(fieldValues.get(ScheduleLocationIntermediateEnum.WTT_DEP)),
                parseTimeString(fieldValues.get(ScheduleLocationIntermediateEnum.WTT_PASS)),
                parseTimeString(fieldValues.get(ScheduleLocationIntermediateEnum.PUB_ARR)),
                parseTimeString(fieldValues.get(ScheduleLocationIntermediateEnum.PUB_DEP)),
                fieldValues.get(ScheduleLocationIntermediateEnum.PLATFORM),
                fieldValues.get(ScheduleLocationIntermediateEnum.LINE),
                fieldValues.get(ScheduleLocationIntermediateEnum.PATH),
                fieldValues.get(ScheduleLocationIntermediateEnum.ACTIVITY),
                fieldValues.get(ScheduleLocationIntermediateEnum.ENG_ALLOWANCE),
                fieldValues.get(ScheduleLocationIntermediateEnum.PATHING_ALLOWANCE),
                fieldValues.get(ScheduleLocationIntermediateEnum.PERF_ALLOWANCE),
                fieldValues.get(ScheduleLocationIntermediateEnum.RESERVED),
                fieldValues.get(ScheduleLocationIntermediateEnum.SPARE)
        );
    }

    private static String parseTimeString(String timeString) {
        if(timeString == null || timeString.trim().isEmpty()) {
            return "";
        }

        StringBuilder stringBuilder = new StringBuilder();

        stringBuilder.append(timeString.charAt(0))
                .append(timeString.charAt(1))
                .append(':')
                .append(timeString.charAt(2))
                .append(timeString.charAt(3))
                .append(':');

        // Half minute string?
        if (timeString.length() == 5) {
            stringBuilder.append('3');
        } else {
            stringBuilder.append('0');
        }

        stringBuilder.append('0');

        return stringBuilder.toString();
    }

    private static String parseTiplocString(String tiplocString) {
        if (tiplocString == null || tiplocString.isEmpty()) {
            return "";
        }

        // If the TIPLOC is of length 8, it has a number in the final position we need to remove!
        if(tiplocString.length() == 8) {
            return tiplocString.substring(0, 7).trim();
        }

        return tiplocString;
    }
}
