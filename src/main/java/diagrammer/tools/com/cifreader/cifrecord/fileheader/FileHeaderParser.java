/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.fileheader;

import java.util.LinkedHashMap;
import java.util.Map;

import diagrammer.tools.com.cifreader.cifrecord.CIFParser;

/**
 *
 * @author supershaun
 */
public class FileHeaderParser implements CIFParser<FileHeaderRecord> {

    private final Map<FileHeaderEnum, Integer> fieldLengths;
    private final Map<FileHeaderEnum, String> fieldValues;

    public FileHeaderParser() {
        this.fieldLengths = new LinkedHashMap();
        this.fieldValues = new LinkedHashMap();

        // Initialize default field lengths    
        setUpDefaults();

        for (FileHeaderEnum fileHeaderField : FileHeaderEnum.values()) {
            // Populate each field as empty string
            fieldValues.put(fileHeaderField, "");
        }
    }

    public void setUpDefaults() {
        fieldLengths.put(FileHeaderEnum.RECORD_ID, 2);
        fieldLengths.put(FileHeaderEnum.MAINFRAME_ID, 20);
        fieldLengths.put(FileHeaderEnum.EXTRACT_DATE, 6);
        fieldLengths.put(FileHeaderEnum.EXTRACT_TIME, 4);
        fieldLengths.put(FileHeaderEnum.CURRENT_FILE_REF, 7);
        fieldLengths.put(FileHeaderEnum.LAST_FILE_REF, 7);
        fieldLengths.put(FileHeaderEnum.UPDATE_IND, 1);
        fieldLengths.put(FileHeaderEnum.CIF_VERSION, 1);
        fieldLengths.put(FileHeaderEnum.USER_EXTRACT_STARTDATE, 6);
        fieldLengths.put(FileHeaderEnum.USER_EXTRACT_ENDDATE, 6);
        fieldLengths.put(FileHeaderEnum.SPARE, 20);
    }

    @Override
    public FileHeaderRecord parse(String line) {
        int fieldLength, currentPos = 0;
        String value = "";

        for (FileHeaderEnum field : fieldLengths.keySet()) {
            fieldLength = fieldLengths.get(field);
            value = line.substring(currentPos, currentPos + fieldLength);
            currentPos += fieldLength;

            fieldValues.put(field, value);
        }

        return new FileHeaderRecord(
                fieldValues.get(FileHeaderEnum.RECORD_ID),
                fieldValues.get(FileHeaderEnum.MAINFRAME_ID),
                fieldValues.get(FileHeaderEnum.EXTRACT_DATE),
                fieldValues.get(FileHeaderEnum.EXTRACT_TIME),
                fieldValues.get(FileHeaderEnum.CURRENT_FILE_REF),
                fieldValues.get(FileHeaderEnum.LAST_FILE_REF),
                fieldValues.get(FileHeaderEnum.UPDATE_IND),
                fieldValues.get(FileHeaderEnum.CIF_VERSION),
                fieldValues.get(FileHeaderEnum.USER_EXTRACT_STARTDATE),
                fieldValues.get(FileHeaderEnum.USER_EXTRACT_ENDDATE),
                fieldValues.get(FileHeaderEnum.SPARE)
        );
    }
}
