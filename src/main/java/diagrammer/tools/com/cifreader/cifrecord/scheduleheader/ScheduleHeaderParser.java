/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.scheduleheader;

import diagrammer.tools.com.cifreader.cifbuilder.update.UpdateLocationBuilder;
import java.util.LinkedHashMap;
import java.util.Map;

import diagrammer.tools.com.cifreader.cifrecord.CIFParser;
import java.lang.System.Logger.Level;
import java.util.logging.Logger;

/**
 * Record Identity 2 A M value BS Transaction Type 1 A M N = new, D = delete, R
 * = Revise. See note (1) Train UID 6 X (annnnn) M UNIQUE-ID - See note (2) Date
 * Runs From 6 N M Format yymmdd. Date Runs To 6 N T Format yymmdd. Days Run 7 N
 * T DAYS - See note (3) Bank Holiday Running 1 A O BHX – See Appendix A Train
 * Status 1 A T STATUS - See Appendix A Train Category 2 X T CATEGORY - See
 * Appendix A Train Identity 4 X (nxnn) T TRAIN-IDENTITY. Format nxnn. See note
 * (8) This is the TID, also referred to as headcode (not to confused with
 * operator-controlled NRS headcode below) Headcode 4 N O HEADCODE - See
 * Appendix A NRS headcode, designated by train operator, not to confused with
 * TID above. Course Indicator 1 N M COURSE-IND. Not used to convey data but
 * value ‘1’ always populated. Train Service Code 8 N T SERVICE-CODE – See note
 * (4) Portion Id 1 X O BUSSEC - See Appendix A and note (7) Power Type 3 X T
 * POWER-TYPE - See Appendix A Timing Load 4 X O TIMING-LOAD - See Appendix A
 * Mandatory for train schedules. Speed 3 N T SPEED – See note (5) Operating
 * Characteristics 6 A O OPER-CHARS - 6 x 1 - See Appendix A Seating Class 1 A O
 * CLASS - See Appendix A Sleepers 1 A O SLEEPERS - See Appendix A Reservations
 * 1 A O RESERVATIONS - See Appendix A Connection Indicator 1 A n/a CONNECT-IND.
 * Not used Catering Code 4 A O CATERING - 4 x 1 - See Appendix A Service
 * Branding 4 A O SERVICE-BRAND - 4 x 1 - See Appendix A Spare 1 STP Indicator 1
 * A M* space - if non overlay user. C - STP Cancellation of Permanent schedule
 * N - New STP schedule (not an overlay) O - STP overlay of Permanent schedule P
 * - Permanent
 *
 *
 * @author supershaun
 */
public class ScheduleHeaderParser implements CIFParser<ScheduleHeaderRecord> {

    private final Map<ScheduleHeaderFieldEnum, Integer> fieldLengths;
    private final Map<ScheduleHeaderFieldEnum, String> fieldValues;
    private final Integer expectedLineLength;

    public ScheduleHeaderParser() {
        this.fieldLengths = new LinkedHashMap();
        this.fieldValues = new LinkedHashMap();

        // Initialize default field lengths    
        setUpDefaults();

        for (ScheduleHeaderFieldEnum scheduleHeaderField : ScheduleHeaderFieldEnum.values()) {
            // Populate each field as empty string
            fieldValues.put(scheduleHeaderField, "");
        }

        expectedLineLength = this.fieldLengths.values().stream().mapToInt((t) -> t).sum();
    }

    public void setUpDefaults() {
        fieldLengths.put(ScheduleHeaderFieldEnum.RECORD_ID, 2);
        fieldLengths.put(ScheduleHeaderFieldEnum.ACTION, 1);
        fieldLengths.put(ScheduleHeaderFieldEnum.TRAIN_UID, 6);
        fieldLengths.put(ScheduleHeaderFieldEnum.START_DATE, 6);
        fieldLengths.put(ScheduleHeaderFieldEnum.END_DATE, 6);
        fieldLengths.put(ScheduleHeaderFieldEnum.DAYS_RUN, 7);
        fieldLengths.put(ScheduleHeaderFieldEnum.BHX, 1);
        fieldLengths.put(ScheduleHeaderFieldEnum.TRAIN_STATUS, 1);
        fieldLengths.put(ScheduleHeaderFieldEnum.TRAIN_CATEGORY, 2);
        fieldLengths.put(ScheduleHeaderFieldEnum.TRAIN_IDENTITY, 4);
        fieldLengths.put(ScheduleHeaderFieldEnum.HEADCODE, 4);
        fieldLengths.put(ScheduleHeaderFieldEnum.COURSE_IND, 1);
        fieldLengths.put(ScheduleHeaderFieldEnum.TRAIN_SERVICE_CODE, 8);
        fieldLengths.put(ScheduleHeaderFieldEnum.PORTION_ID, 1);
        fieldLengths.put(ScheduleHeaderFieldEnum.POWER_TYPE, 3);
        fieldLengths.put(ScheduleHeaderFieldEnum.TIMING_LOAD, 4);
        fieldLengths.put(ScheduleHeaderFieldEnum.SPEED, 3);
        fieldLengths.put(ScheduleHeaderFieldEnum.OPERATING_CHARS, 6);
        fieldLengths.put(ScheduleHeaderFieldEnum.SEATING_CLASS, 1);
        fieldLengths.put(ScheduleHeaderFieldEnum.SLEEPERS, 1);
        fieldLengths.put(ScheduleHeaderFieldEnum.RESERVATIONS, 1);
        fieldLengths.put(ScheduleHeaderFieldEnum.CONNECTION_IND, 1);
        fieldLengths.put(ScheduleHeaderFieldEnum.CATERING, 4);
        fieldLengths.put(ScheduleHeaderFieldEnum.BRANDING, 4);
        fieldLengths.put(ScheduleHeaderFieldEnum.SPARE, 1);
        fieldLengths.put(ScheduleHeaderFieldEnum.STP_INDICATOR, 1);
    }

    @Override
    public ScheduleHeaderRecord parse(String line) {
        if (line.length() != expectedLineLength) {
            Logger.getLogger(ScheduleHeaderParser.class.getName())
                    .log(java.util.logging.Level.WARNING,
                            "Line length mismatch (expected {0}, actual {1}) for record {2}\n{3}",
                            new Object[]{expectedLineLength, line.length(), line.substring(0, 2), line});
            
            return null;
        }

        int fieldLength, currentPos = 0;
        String value = "";

        for (ScheduleHeaderFieldEnum field : fieldLengths.keySet()) {
            fieldLength = fieldLengths.get(field);
            value = line.substring(currentPos, currentPos + fieldLength);
            currentPos += fieldLength;

            fieldValues.put(field, value);
        }

        return new ScheduleHeaderRecord(
                fieldValues.get(ScheduleHeaderFieldEnum.RECORD_ID),
                fieldValues.get(ScheduleHeaderFieldEnum.ACTION),
                fieldValues.get(ScheduleHeaderFieldEnum.TRAIN_UID),
                fieldValues.get(ScheduleHeaderFieldEnum.START_DATE),
                fieldValues.get(ScheduleHeaderFieldEnum.END_DATE),
                fieldValues.get(ScheduleHeaderFieldEnum.DAYS_RUN),
                fieldValues.get(ScheduleHeaderFieldEnum.BHX),
                fieldValues.get(ScheduleHeaderFieldEnum.TRAIN_STATUS),
                fieldValues.get(ScheduleHeaderFieldEnum.TRAIN_CATEGORY),
                fieldValues.get(ScheduleHeaderFieldEnum.TRAIN_IDENTITY),
                fieldValues.get(ScheduleHeaderFieldEnum.HEADCODE),
                fieldValues.get(ScheduleHeaderFieldEnum.COURSE_IND),
                fieldValues.get(ScheduleHeaderFieldEnum.TRAIN_SERVICE_CODE),
                fieldValues.get(ScheduleHeaderFieldEnum.PORTION_ID),
                fieldValues.get(ScheduleHeaderFieldEnum.POWER_TYPE),
                fieldValues.get(ScheduleHeaderFieldEnum.TIMING_LOAD),
                fieldValues.get(ScheduleHeaderFieldEnum.SPEED),
                fieldValues.get(ScheduleHeaderFieldEnum.OPERATING_CHARS),
                fieldValues.get(ScheduleHeaderFieldEnum.SEATING_CLASS),
                fieldValues.get(ScheduleHeaderFieldEnum.SLEEPERS),
                fieldValues.get(ScheduleHeaderFieldEnum.RESERVATIONS),
                fieldValues.get(ScheduleHeaderFieldEnum.CONNECTION_IND),
                fieldValues.get(ScheduleHeaderFieldEnum.CATERING),
                fieldValues.get(ScheduleHeaderFieldEnum.BRANDING),
                fieldValues.get(ScheduleHeaderFieldEnum.SPARE),
                fieldValues.get(ScheduleHeaderFieldEnum.STP_INDICATOR)
        );
    }
}
