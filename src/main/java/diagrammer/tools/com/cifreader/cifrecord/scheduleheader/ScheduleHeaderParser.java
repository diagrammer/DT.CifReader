/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.scheduleheader;

import java.util.List;
import java.util.Map;

import diagrammer.tools.com.cifreader.cifrecord.AbstractFixedWidthParser;
import diagrammer.tools.com.cifreader.cifrecord.FieldDefinition;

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
public class ScheduleHeaderParser extends
        AbstractFixedWidthParser<ScheduleHeaderFieldEnum, ScheduleHeaderRecord> {

    private static final List<FieldDefinition<ScheduleHeaderFieldEnum>> FIELDS =
            List.of(
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.RECORD_ID, 2),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.ACTION, 1),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.TRAIN_UID, 6),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.START_DATE, 6),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.END_DATE, 6),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.DAYS_RUN, 7),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.BHX, 1),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.TRAIN_STATUS, 1),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.TRAIN_CATEGORY, 2),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.TRAIN_IDENTITY, 4),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.HEADCODE, 4),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.COURSE_IND, 1),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.TRAIN_SERVICE_CODE, 8),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.PORTION_ID, 1),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.POWER_TYPE, 3),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.TIMING_LOAD, 4),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.SPEED, 3),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.OPERATING_CHARS, 6),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.SEATING_CLASS, 1),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.SLEEPERS, 1),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.RESERVATIONS, 1),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.CONNECTION_IND, 1),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.CATERING, 4),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.BRANDING, 4),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.SPARE, 1),
                    new FieldDefinition<>(ScheduleHeaderFieldEnum.STP_INDICATOR, 1)
            );

    public ScheduleHeaderParser() {
        super(FIELDS, false);
    }

    @Override
    protected ScheduleHeaderRecord buildRecord(
            Map<ScheduleHeaderFieldEnum, String> fieldValues) {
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
