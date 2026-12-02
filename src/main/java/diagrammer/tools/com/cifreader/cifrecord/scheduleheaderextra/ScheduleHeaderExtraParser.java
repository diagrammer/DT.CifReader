/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.scheduleheaderextra;

import java.util.List;
import java.util.Map;

import diagrammer.tools.com.cifreader.cifrecord.AbstractFixedWidthParser;
import diagrammer.tools.com.cifreader.cifrecord.FieldDefinition;

/**
 * RECORD LAYOUTS RECORD LAYOUTS Record Identity 2 A M value BX Traction Class 4
 * A n/a PREF-TRACT. Not used UIC Code 5 N O UIC-CODE - See note (1) ATOC Code 2
 * A M ATOC-CODE – See Appendix A Applicable Timetable Code 1 A M ATS-CODE – See
 * Appendix A Reserved field 8 X n/a RSID – See note (2) Reserved field 1 A n/a
 * Data source – See note (3) Spare 57
 *
 *
 * @author supershaun
 */
public class ScheduleHeaderExtraParser extends
        AbstractFixedWidthParser<ScheduleHeaderExtraFieldEnum, ScheduleHeaderExtraRecord> {

    private static final List<FieldDefinition<ScheduleHeaderExtraFieldEnum>> FIELDS =
            List.of(
                    new FieldDefinition<>(ScheduleHeaderExtraFieldEnum.RECORD, 2),
                    new FieldDefinition<>(ScheduleHeaderExtraFieldEnum.TRACTION_CLASS, 4),
                    new FieldDefinition<>(ScheduleHeaderExtraFieldEnum.UIC_CODE, 5),
                    new FieldDefinition<>(ScheduleHeaderExtraFieldEnum.ATOC_CODE, 2),
                    new FieldDefinition<>(ScheduleHeaderExtraFieldEnum.APPLICABLE_TT, 2),
                    new FieldDefinition<>(ScheduleHeaderExtraFieldEnum.RSID, 8),
                    new FieldDefinition<>(ScheduleHeaderExtraFieldEnum.DATA_SOURCE, 1),
                    new FieldDefinition<>(ScheduleHeaderExtraFieldEnum.SPARE, 56)
            );

    public ScheduleHeaderExtraParser() {
        super(FIELDS, false);
    }

    @Override
    protected ScheduleHeaderExtraRecord buildRecord(
            Map<ScheduleHeaderExtraFieldEnum, String> fieldValues) {
        return new ScheduleHeaderExtraRecord(
                fieldValues.get(ScheduleHeaderExtraFieldEnum.RECORD), 
                fieldValues.get(ScheduleHeaderExtraFieldEnum.TRACTION_CLASS),
                fieldValues.get(ScheduleHeaderExtraFieldEnum.UIC_CODE),
                fieldValues.get(ScheduleHeaderExtraFieldEnum.ATOC_CODE),
                fieldValues.get(ScheduleHeaderExtraFieldEnum.APPLICABLE_TT),
                fieldValues.get(ScheduleHeaderExtraFieldEnum.RSID),
                fieldValues.get(ScheduleHeaderExtraFieldEnum.DATA_SOURCE));
    }
}
