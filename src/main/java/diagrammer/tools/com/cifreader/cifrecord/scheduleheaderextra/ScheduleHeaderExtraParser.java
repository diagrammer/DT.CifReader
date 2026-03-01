/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.scheduleheaderextra;

import java.util.LinkedHashMap;
import java.util.Map;

import diagrammer.tools.com.cifreader.cifrecord.CIFParser;
import java.util.logging.Logger;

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
public class ScheduleHeaderExtraParser implements CIFParser<ScheduleHeaderExtraRecord>{

    private final Map<ScheduleHeaderExtraFieldEnum, Integer> fieldLengths;
    private final Map<ScheduleHeaderExtraFieldEnum, String> fieldValues;
    private final Integer expectedLineLength;

    public ScheduleHeaderExtraParser() {
        this.fieldLengths = new LinkedHashMap();
        this.fieldValues = new LinkedHashMap();

        // Initialize default field lengths    
        setUpDefaults();

        for (ScheduleHeaderExtraFieldEnum scheduleHeaderExtraField : ScheduleHeaderExtraFieldEnum.values()) {
            // Populate each field as empty string
            fieldValues.put(scheduleHeaderExtraField, "");
        }
        
        this.expectedLineLength = fieldLengths.values().stream().mapToInt((t) -> t).sum();
    }

    public void setUpDefaults() {
        fieldLengths.put(ScheduleHeaderExtraFieldEnum.RECORD, 2);
        fieldLengths.put(ScheduleHeaderExtraFieldEnum.TRACTION_CLASS, 4);
        fieldLengths.put(ScheduleHeaderExtraFieldEnum.UIC_CODE, 5);
        fieldLengths.put(ScheduleHeaderExtraFieldEnum.ATOC_CODE, 2);
        fieldLengths.put(ScheduleHeaderExtraFieldEnum.APPLICABLE_TT, 2);
        fieldLengths.put(ScheduleHeaderExtraFieldEnum.RSID, 8);
        fieldLengths.put(ScheduleHeaderExtraFieldEnum.DATA_SOURCE, 1);
        fieldLengths.put(ScheduleHeaderExtraFieldEnum.SPARE, 56);
    }

    @Override
    public ScheduleHeaderExtraRecord parse(String line) {
        
        if (line.length() != expectedLineLength) {
            Logger.getLogger(ScheduleHeaderExtraParser.class.getName())
                    .log(java.util.logging.Level.WARNING,
                            "Line length mismatch (expected {0}, actual {1}) for record {2}\n{3}",
                            new Object[]{expectedLineLength, line.length(), line.substring(0, 2), line});
            
            return null;
        }
        
        int fieldLength, currentPos = 0;
        String value;

        for (ScheduleHeaderExtraFieldEnum field : fieldLengths.keySet()) {
            fieldLength = fieldLengths.get(field);
            value = line.substring(currentPos, currentPos + fieldLength);
            currentPos += fieldLength;

            fieldValues.put(field, value);
        }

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
