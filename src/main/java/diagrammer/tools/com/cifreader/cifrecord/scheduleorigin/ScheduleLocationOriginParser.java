/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.scheduleorigin;

import java.util.List;
import java.util.Map;

import diagrammer.tools.com.cifreader.cifrecord.AbstractFixedWidthParser;
import diagrammer.tools.com.cifreader.cifrecord.FieldDefinition;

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
public class ScheduleLocationOriginParser extends
        AbstractFixedWidthParser<ScheduleLocationOriginEnum, ScheduleLocationOriginRecord> {

    private static final List<FieldDefinition<ScheduleLocationOriginEnum>> FIELDS =
            List.of(
                    new FieldDefinition<>(ScheduleLocationOriginEnum.RECORD, 2),
                    new FieldDefinition<>(ScheduleLocationOriginEnum.LOCATION, 8),
                    new FieldDefinition<>(ScheduleLocationOriginEnum.WTT_DEP, 5),
                    new FieldDefinition<>(ScheduleLocationOriginEnum.PUB_DEP, 4),
                    new FieldDefinition<>(ScheduleLocationOriginEnum.PLATFORM, 3),
                    new FieldDefinition<>(ScheduleLocationOriginEnum.LINE, 3),
                    new FieldDefinition<>(ScheduleLocationOriginEnum.ENG_ALLOWANCE, 2),
                    new FieldDefinition<>(ScheduleLocationOriginEnum.PATH_ALLOWANCE, 2),
                    new FieldDefinition<>(ScheduleLocationOriginEnum.ACTIVITY, 12),
                    new FieldDefinition<>(ScheduleLocationOriginEnum.PERF_ALLOWANCE, 2),
                    new FieldDefinition<>(ScheduleLocationOriginEnum.RESERVED, 3),
                    new FieldDefinition<>(ScheduleLocationOriginEnum.SPARE, 34)
            );

    public ScheduleLocationOriginParser() {
        super(FIELDS, true);
    }

    @Override
    protected ScheduleLocationOriginRecord buildRecord(
            Map<ScheduleLocationOriginEnum, String> fieldValues) {
        return new ScheduleLocationOriginRecord(
                fieldValues.get(ScheduleLocationOriginEnum.RECORD),
                parseTiplocString(fieldValues.get(ScheduleLocationOriginEnum.LOCATION)),
                parseTimeString(fieldValues.get(ScheduleLocationOriginEnum.WTT_DEP)),
                parseTimeString(fieldValues.get(ScheduleLocationOriginEnum.PUB_DEP)),
                fieldValues.get(ScheduleLocationOriginEnum.PLATFORM),
                fieldValues.get(ScheduleLocationOriginEnum.LINE),
                fieldValues.get(ScheduleLocationOriginEnum.ENG_ALLOWANCE),
                fieldValues.get(ScheduleLocationOriginEnum.PATH_ALLOWANCE),
                fieldValues.get(ScheduleLocationOriginEnum.ACTIVITY),
                fieldValues.get(ScheduleLocationOriginEnum.PERF_ALLOWANCE),
                fieldValues.get(ScheduleLocationOriginEnum.RESERVED),
                fieldValues.get(ScheduleLocationOriginEnum.SPARE));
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
