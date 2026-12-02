/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.cer;

import java.util.List;
import java.util.Map;

import diagrammer.tools.com.cifreader.cifrecord.AbstractFixedWidthParser;
import diagrammer.tools.com.cifreader.cifrecord.FieldDefinition;

/**
 *  Record Identity             2 A M value CR 
 *  Location                    8 X (xxxxxxxn) M LOCATION (TIPLOC + Suffix)
 *  Train Category              2 X M CATEGORY – See Appendix A
 *  Train Identity              4 X (nxnn) M TRAIN-IDENTITY – Format nxnn. See note (2) This is the TID, also referred to as headcode (not to be confused with operator-controlled NRS headcode, below)
 *  Headcode                    4 N O HEADCODE– See Appendix A NRS headcode, designated by train operator, not to be confused with TID above.
 *  Course Indicator            1 N M COURSE-IND. Not used to convey data but value ‘1’ is always populated.
 *  Train Service Code          8 N M SERVICE-CODE – See note (3)
 *  Portion Id                  1 X O BUSSEC– See Appendix A and note (7)
 *  Power Type                  3 X M POWER-TYPE– See Appendix A
 *  Timing Load                 4 X O TIMING-LOAD– See Appendix A Mandatory for train schedules.
 *  Speed                       3 N M SPEED - See note (4)
 *  Operating Characteristics   6 A O OPER-CHARS - 6 x 1– See Appendix A
 *  Seating Class               1 A O CLASS– See Appendix A
 *  Sleepers                    1 A O SLEEPERS– See Appendix A
 *  Reservations                1 A O RESERVATIONS– See Appendix A
 *  Connection Indicator        1 A N/A CONNECT-IND – Not used
 *  Catering Code               4 A O CATERING - 4 x 1– See Appendix A
 *  Service Branding            4 A O SERVICE-BRAND - 4 x 1– See Appendix A
 *  Traction Class              4 N/A PREF-TRACT. Not used
 *  UIC Code                    5 N O UIC-CODE - See note (5)
 *  Reserved field              8 X N/A RSID – See note (6)
 *  Spare                       5
 * @author supershaun
 */
public class ChangeEnRouteParser extends
        AbstractFixedWidthParser<ChangeEnRouteEnum, ChangeEnRouteRecord> {

    private static final List<FieldDefinition<ChangeEnRouteEnum>> FIELDS =
            List.of(
                    new FieldDefinition<>(ChangeEnRouteEnum.RECORD_ID, 2),
                    new FieldDefinition<>(ChangeEnRouteEnum.LOCATION, 8),
                    new FieldDefinition<>(ChangeEnRouteEnum.TRAIN_CATEGORY, 2),
                    new FieldDefinition<>(ChangeEnRouteEnum.TRAIN_IDENTITY, 4),
                    new FieldDefinition<>(ChangeEnRouteEnum.HEADCODE, 4),
                    new FieldDefinition<>(ChangeEnRouteEnum.COURSE_IND, 1),
                    new FieldDefinition<>(ChangeEnRouteEnum.TRAIN_SERVICE_CODE, 8),
                    new FieldDefinition<>(ChangeEnRouteEnum.PORTION_ID, 1),
                    new FieldDefinition<>(ChangeEnRouteEnum.POWER_TYPE, 3),
                    new FieldDefinition<>(ChangeEnRouteEnum.TIMING_LOAD, 4),
                    new FieldDefinition<>(ChangeEnRouteEnum.SPEED, 3),
                    new FieldDefinition<>(ChangeEnRouteEnum.OPERATING_CHARS, 6),
                    new FieldDefinition<>(ChangeEnRouteEnum.SEATING_CLASS, 1),
                    new FieldDefinition<>(ChangeEnRouteEnum.SLEEPERS, 1),
                    new FieldDefinition<>(ChangeEnRouteEnum.RESERVATIONS, 1),
                    new FieldDefinition<>(ChangeEnRouteEnum.CONNECTION_IND, 1),
                    new FieldDefinition<>(ChangeEnRouteEnum.CATERING, 4),
                    new FieldDefinition<>(ChangeEnRouteEnum.BRANDING, 4),
                    new FieldDefinition<>(ChangeEnRouteEnum.UIC_CODE, 4),
                    new FieldDefinition<>(ChangeEnRouteEnum.TRACTION, 5),
                    new FieldDefinition<>(ChangeEnRouteEnum.RESERVED, 8),
                    new FieldDefinition<>(ChangeEnRouteEnum.SPARE, 5)
            );

    public ChangeEnRouteParser() {
        super(FIELDS, false);
    }

    @Override
    protected ChangeEnRouteRecord buildRecord(
            Map<ChangeEnRouteEnum, String> fieldValues) {
        return new ChangeEnRouteRecord(
                fieldValues.get(ChangeEnRouteEnum.RECORD_ID),
                fieldValues.get(ChangeEnRouteEnum.LOCATION),
                fieldValues.get(ChangeEnRouteEnum.TRAIN_CATEGORY),
                fieldValues.get(ChangeEnRouteEnum.TRAIN_IDENTITY),
                fieldValues.get(ChangeEnRouteEnum.HEADCODE),
                fieldValues.get(ChangeEnRouteEnum.COURSE_IND),
                fieldValues.get(ChangeEnRouteEnum.TRAIN_SERVICE_CODE),
                fieldValues.get(ChangeEnRouteEnum.PORTION_ID),
                fieldValues.get(ChangeEnRouteEnum.POWER_TYPE),
                fieldValues.get(ChangeEnRouteEnum.TIMING_LOAD),
                fieldValues.get(ChangeEnRouteEnum.SPEED),
                fieldValues.get(ChangeEnRouteEnum.OPERATING_CHARS),
                fieldValues.get(ChangeEnRouteEnum.SEATING_CLASS),
                fieldValues.get(ChangeEnRouteEnum.SLEEPERS),
                fieldValues.get(ChangeEnRouteEnum.RESERVATIONS),
                fieldValues.get(ChangeEnRouteEnum.CONNECTION_IND),
                fieldValues.get(ChangeEnRouteEnum.CATERING),
                fieldValues.get(ChangeEnRouteEnum.BRANDING),
                fieldValues.get(ChangeEnRouteEnum.UIC_CODE),
                fieldValues.get(ChangeEnRouteEnum.TRACTION),
                fieldValues.get(ChangeEnRouteEnum.RESERVED),
                fieldValues.get(ChangeEnRouteEnum.SPARE)
        );
    }
}
