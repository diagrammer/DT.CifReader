/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.scheduledest;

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
 * ACTIVITY - 6 x 2– See Appendix A and note (3) Reserved field 3 X N/A Reserved
 * for downstream use (Thameslink) Spare 34
 *
 * @author supershaun
 */
public class ScheduleLocationDestinationParser extends
        AbstractFixedWidthParser<ScheduleLocationDestinationEnum, ScheduleLocationDestinationRecord> {

    private static final List<FieldDefinition<ScheduleLocationDestinationEnum>> FIELDS =
            List.of(
                    new FieldDefinition<>(ScheduleLocationDestinationEnum.RECORD, 2),
                    new FieldDefinition<>(ScheduleLocationDestinationEnum.LOCATION, 8),
                    new FieldDefinition<>(ScheduleLocationDestinationEnum.WTT_ARR, 5),
                    new FieldDefinition<>(ScheduleLocationDestinationEnum.PUB_ARR, 4),
                    new FieldDefinition<>(ScheduleLocationDestinationEnum.PLATFORM, 3),
                    new FieldDefinition<>(ScheduleLocationDestinationEnum.PATH, 3),
                    new FieldDefinition<>(ScheduleLocationDestinationEnum.ACTIVITY, 12),
                    new FieldDefinition<>(ScheduleLocationDestinationEnum.SPARE, 43)
            );

    public ScheduleLocationDestinationParser() {
        super(FIELDS, true);
    }

    @Override
    protected ScheduleLocationDestinationRecord buildRecord(
            Map<ScheduleLocationDestinationEnum, String> fieldValues) {
        return new ScheduleLocationDestinationRecord(
                fieldValues.get(ScheduleLocationDestinationEnum.RECORD),
                parseTiplocString(fieldValues.get(ScheduleLocationDestinationEnum.LOCATION)),
                parseTimeString(fieldValues.get(ScheduleLocationDestinationEnum.WTT_ARR)),
                parseTimeString(fieldValues.get(ScheduleLocationDestinationEnum.PUB_ARR)),
                fieldValues.get(ScheduleLocationDestinationEnum.PLATFORM),
                fieldValues.get(ScheduleLocationDestinationEnum.PATH),
                fieldValues.get(ScheduleLocationDestinationEnum.ACTIVITY),
                fieldValues.get(ScheduleLocationDestinationEnum.SPARE));
    }

    private static String parseTimeString(String timeString) {
        if (timeString == null || timeString.trim().isEmpty()) {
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
