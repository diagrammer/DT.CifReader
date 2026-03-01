/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.scheduledest;

import java.util.LinkedHashMap;
import java.util.Map;

import diagrammer.tools.com.cifreader.cifrecord.CIFParser;
import diagrammer.tools.com.cifreader.cifrecord.scheduleheader.ScheduleHeaderParser;
import java.util.logging.Logger;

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
public class ScheduleLocationDestinationParser implements CIFParser<ScheduleLocationDestinationRecord> {

    private final Map<ScheduleLocationDestinationEnum, Integer> fieldLengths;
    private final Map<ScheduleLocationDestinationEnum, String> fieldValues;
    private final Integer expectedLineLength;
    
    private final StringBuilder stringBuilder;

    public ScheduleLocationDestinationParser() {
        this.stringBuilder = new StringBuilder();
        this.fieldLengths = new LinkedHashMap();
        this.fieldValues = new LinkedHashMap();
        
        // Initialize default field lengths    
        setUpDefaults();

        for (ScheduleLocationDestinationEnum scheduleLocationDestinationField : ScheduleLocationDestinationEnum.values()) {
            // Populate each field as empty string
            fieldValues.put(scheduleLocationDestinationField, "");
        }
        
        this.expectedLineLength = fieldLengths.values().stream().mapToInt((t) -> t).sum();
    }

    public void setUpDefaults() {

        // RECORD, LOCATION, WTT_ARR, PUB_ARR, PLATFORM, PATH, ACTIVITY, RESERVED, SPARE
        fieldLengths.put(ScheduleLocationDestinationEnum.RECORD, 2);
        fieldLengths.put(ScheduleLocationDestinationEnum.LOCATION, 8);
        fieldLengths.put(ScheduleLocationDestinationEnum.WTT_ARR, 5);
        fieldLengths.put(ScheduleLocationDestinationEnum.PUB_ARR, 4);
        fieldLengths.put(ScheduleLocationDestinationEnum.PLATFORM, 3);
        fieldLengths.put(ScheduleLocationDestinationEnum.PATH, 3);
        fieldLengths.put(ScheduleLocationDestinationEnum.ACTIVITY, 12);
        fieldLengths.put(ScheduleLocationDestinationEnum.RESERVED, 3);
        fieldLengths.put(ScheduleLocationDestinationEnum.SPARE, 34);
    }

    @Override
    public ScheduleLocationDestinationRecord parse(String line) {
        if (line.length() != expectedLineLength) {
            Logger.getLogger(ScheduleHeaderParser.class.getName())
                    .log(java.util.logging.Level.WARNING,
                            "Line length mismatch (expected {0}, actual {1}) for record {2}\n{3}",
                            new Object[]{expectedLineLength, line.length(), line.substring(0, 2), line});
            
            return null;
        }        
        
        int fieldLength, currentPos = 0;
        String value = "";

        for (ScheduleLocationDestinationEnum field : fieldLengths.keySet()) {
            fieldLength = fieldLengths.get(field);
            value = line.substring(currentPos, currentPos + fieldLength).trim();
            currentPos += fieldLength;

            fieldValues.put(field, value);
        }

        return new ScheduleLocationDestinationRecord(
                fieldValues.get(ScheduleLocationDestinationEnum.RECORD),
                parseTiplocString(fieldValues.get(ScheduleLocationDestinationEnum.LOCATION)),
                parseTimeString(fieldValues.get(ScheduleLocationDestinationEnum.WTT_ARR)),
                parseTimeString(fieldValues.get(ScheduleLocationDestinationEnum.PUB_ARR)),
                fieldValues.get(ScheduleLocationDestinationEnum.PLATFORM),
                fieldValues.get(ScheduleLocationDestinationEnum.PATH),
                fieldValues.get(ScheduleLocationDestinationEnum.ACTIVITY),
                fieldValues.get(ScheduleLocationDestinationEnum.RESERVED),
                fieldValues.get(ScheduleLocationDestinationEnum.SPARE));
    }

    private String parseTimeString(String timeString) {
        if (timeString == null || timeString.trim().isEmpty()) {
            return "";
        }

        stringBuilder.setLength(0);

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

    private String parseTiplocString(String tiplocString) {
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
