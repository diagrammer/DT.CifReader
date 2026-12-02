/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.fileheader;

import java.util.List;
import java.util.Map;

import diagrammer.tools.com.cifreader.cifrecord.AbstractFixedWidthParser;
import diagrammer.tools.com.cifreader.cifrecord.FieldDefinition;

/**
 *
 * @author supershaun
 */
public class FileHeaderParser extends
        AbstractFixedWidthParser<FileHeaderEnum, FileHeaderRecord> {

    private static final List<FieldDefinition<FileHeaderEnum>> FIELDS =
            List.of(
                    new FieldDefinition<>(FileHeaderEnum.RECORD_ID, 2),
                    new FieldDefinition<>(FileHeaderEnum.MAINFRAME_ID, 20),
                    new FieldDefinition<>(FileHeaderEnum.EXTRACT_DATE, 6),
                    new FieldDefinition<>(FileHeaderEnum.EXTRACT_TIME, 4),
                    new FieldDefinition<>(FileHeaderEnum.CURRENT_FILE_REF, 7),
                    new FieldDefinition<>(FileHeaderEnum.LAST_FILE_REF, 7),
                    new FieldDefinition<>(FileHeaderEnum.UPDATE_IND, 1),
                    new FieldDefinition<>(FileHeaderEnum.CIF_VERSION, 1),
                    new FieldDefinition<>(FileHeaderEnum.USER_EXTRACT_STARTDATE, 6),
                    new FieldDefinition<>(FileHeaderEnum.USER_EXTRACT_ENDDATE, 6),
                    new FieldDefinition<>(FileHeaderEnum.SPARE, 20)
            );

    public FileHeaderParser() {
        super(FIELDS, false);
    }

    @Override
    protected FileHeaderRecord buildRecord(
            Map<FileHeaderEnum, String> fieldValues) {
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
