/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.scheduleintermediate;

import java.util.LinkedHashMap;
import java.util.Map;

import diagrammer.tools.com.cifreader.cifrecord.CIFParser;
import diagrammer.tools.com.cifreader.cifrecord.scheduleheader.ScheduleHeaderParser;
import java.util.logging.Logger;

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
public class ScheduleLocationIntermediateParser implements CIFParser<ScheduleLocationIntermediateRecord> {

    private final Map<ScheduleLocationIntermediateEnum, Integer> fieldLengths;
    private final Map<ScheduleLocationIntermediateEnum, String> fieldValues;
    private final Integer expectedLineLength;
    
    private final StringBuilder stringBuilder;

    public ScheduleLocationIntermediateParser() {
        this.stringBuilder = new StringBuilder();
        
        this.fieldLengths = new LinkedHashMap();
        this.fieldValues = new LinkedHashMap();

        // Initialize default field lengths    
        setUpDefaults();

        for (ScheduleLocationIntermediateEnum scheduleLocationIntermediateField : ScheduleLocationIntermediateEnum.values()) {
            // Populate each field as empty string
            fieldValues.put(scheduleLocationIntermediateField, "");
        }
        
        this.expectedLineLength = fieldLengths.values().stream().mapToInt((t) -> t).sum();
    }

    private void setUpDefaults() {
        // RECORD, LOCATION, WTT_ARR, PUB_ARR, PLATFORM, PATH, ACTIVITY, RESERVED, SPARE
        fieldLengths.put(ScheduleLocationIntermediateEnum.RECORD, 2);
        fieldLengths.put(ScheduleLocationIntermediateEnum.LOCATION, 8);
        fieldLengths.put(ScheduleLocationIntermediateEnum.WTT_ARR, 5);
        fieldLengths.put(ScheduleLocationIntermediateEnum.WTT_DEP, 5);
        fieldLengths.put(ScheduleLocationIntermediateEnum.WTT_PASS, 5);
        fieldLengths.put(ScheduleLocationIntermediateEnum.PUB_ARR, 4);
        fieldLengths.put(ScheduleLocationIntermediateEnum.PUB_DEP, 4);
        fieldLengths.put(ScheduleLocationIntermediateEnum.PLATFORM, 3);
        fieldLengths.put(ScheduleLocationIntermediateEnum.LINE, 3);
        fieldLengths.put(ScheduleLocationIntermediateEnum.PATH, 3);
        fieldLengths.put(ScheduleLocationIntermediateEnum.ACTIVITY, 12);
        fieldLengths.put(ScheduleLocationIntermediateEnum.ENG_ALLOWANCE, 2);
        fieldLengths.put(ScheduleLocationIntermediateEnum.PATHING_ALLOWANCE, 2);
        fieldLengths.put(ScheduleLocationIntermediateEnum.PERF_ALLOWANCE, 2);
        fieldLengths.put(ScheduleLocationIntermediateEnum.RESERVED, 5);
        fieldLengths.put(ScheduleLocationIntermediateEnum.SPARE, 15);

    }

    @Override
    public ScheduleLocationIntermediateRecord parse(String line) {
        if (line.length() != expectedLineLength) {
            Logger.getLogger(ScheduleLocationIntermediateParser.class.getName())
                    .log(java.util.logging.Level.WARNING,
                            "Line length mismatch (expected {0}, actual {1}) for record {2}\n{3}",
                            new Object[]{expectedLineLength, line.length(), line.substring(0, 2), line});
            
            return null;
        }
        
        int fieldLength, currentPos = 0;
        String value = "";

        for (ScheduleLocationIntermediateEnum field : fieldLengths.keySet()) {
            fieldLength = fieldLengths.get(field);
            value = line.substring(currentPos, currentPos + fieldLength).trim();
            currentPos += fieldLength;

            fieldValues.put(field, value);
        }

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
