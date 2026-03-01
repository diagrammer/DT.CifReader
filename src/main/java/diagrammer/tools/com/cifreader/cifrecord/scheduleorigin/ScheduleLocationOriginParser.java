/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.scheduleorigin;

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
 * ACTIVITY - 6 x 2– See Appendix A and note (3) Performance Allowance 2 X (na)
 * O PERFORM-ALLOW – See Appendix A Reserved field 3 X N/A Reserved for
 * downstream use (Thameslink) Spare 34
 *
 * @author supershaun
 */
public class ScheduleLocationOriginParser implements CIFParser<ScheduleLocationOriginRecord> {

    private final Map<ScheduleLocationOriginEnum, Integer> fieldLengths;
    private final Map<ScheduleLocationOriginEnum, String> fieldValues;
    private final Integer expectedLineLength;
    
    private final StringBuilder stringBuilder;

    public ScheduleLocationOriginParser() {
        this.stringBuilder = new StringBuilder();
        this.fieldLengths = new LinkedHashMap();
        this.fieldValues = new LinkedHashMap();

        // Initialize default field lengths    
        setUpDefaults();

        for (ScheduleLocationOriginEnum scheduleLocationOriginField : ScheduleLocationOriginEnum.values()) {
            // Populate each field as empty string
            fieldValues.put(scheduleLocationOriginField, "");
        }
        
        this.expectedLineLength = fieldLengths.values().stream().mapToInt((t) -> t).sum();
    }

    public void setUpDefaults() {
        fieldLengths.put(ScheduleLocationOriginEnum.RECORD, 2);
        fieldLengths.put(ScheduleLocationOriginEnum.LOCATION, 8);
        fieldLengths.put(ScheduleLocationOriginEnum.WTT_DEP, 5);
        fieldLengths.put(ScheduleLocationOriginEnum.PUB_DEP, 4);
        fieldLengths.put(ScheduleLocationOriginEnum.PLATFORM, 3);
        fieldLengths.put(ScheduleLocationOriginEnum.LINE, 3);
        fieldLengths.put(ScheduleLocationOriginEnum.ENG_ALLOWANCE, 2);
        fieldLengths.put(ScheduleLocationOriginEnum.PATH_ALLOWANCE, 2);
        fieldLengths.put(ScheduleLocationOriginEnum.ACTIVITY, 12);
        fieldLengths.put(ScheduleLocationOriginEnum.PERF_ALLOWANCE, 2);
        fieldLengths.put(ScheduleLocationOriginEnum.RESERVED, 3);
        fieldLengths.put(ScheduleLocationOriginEnum.SPARE, 34);
    }

    @Override
    public ScheduleLocationOriginRecord parse(String line) {
        if (line.length() != expectedLineLength) {
            Logger.getLogger(ScheduleLocationOriginParser.class.getName())
                    .log(java.util.logging.Level.WARNING,
                            "Line length mismatch (expected {0}, actual {1}) for record {2}\n{3}",
                            new Object[]{expectedLineLength, line.length(), line.substring(0, 2), line});
            
            return null;
        }
        
        int fieldLength, currentPos = 0;
        String value = "";

        for (ScheduleLocationOriginEnum field : fieldLengths.keySet()) {
            fieldLength = fieldLengths.get(field);
            value = line.substring(currentPos, currentPos + fieldLength).trim();
            currentPos += fieldLength;

            fieldValues.put(field, value);
        }

        // Some light cleaning of the data here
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

    private String parseTimeString(String timeString) {
        if(timeString == null || timeString.trim().isEmpty()) {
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
