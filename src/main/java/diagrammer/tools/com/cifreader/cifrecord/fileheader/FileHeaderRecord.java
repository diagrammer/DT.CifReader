/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.fileheader;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.opencsv.bean.CsvIgnore;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 *
 * @author supershaun
 */
@JsonAutoDetect(
        fieldVisibility = JsonAutoDetect.Visibility.ANY,
        getterVisibility = JsonAutoDetect.Visibility.NONE,
        isGetterVisibility = JsonAutoDetect.Visibility.NONE
)
public record FileHeaderRecord(
        String RECORD_ID,
        String MAINFRAME_ID,
        String EXTRACT_DATE,
        String EXTRACT_TIME,
        String CURRENT_FILE_REF,
        String LAST_FILE_REF,
        String UPDATE_IND,
        String CIF_VERSION,
        String USER_EXTRACT_STARTDATE,
        String USER_EXTRACT_ENDDATE,
        String SPARE
        ) {

    @CsvIgnore
    public final static FileHeaderRecord POISON_PILL = new FileHeaderRecord(null, null, null, null, null, null, null, null, null, null, null);

    public boolean isPoisonPill() {
        return this == POISON_PILL;
    }

    public LocalDate getExtractDateAsLocalDate() {
        Integer day = Integer.valueOf(EXTRACT_DATE.substring(0, 2));
        Integer month = Integer.valueOf(EXTRACT_DATE.substring(2, 4));
        Integer year = Integer.valueOf(EXTRACT_DATE.substring(4, 6)) + 2000;

        return LocalDate.of(year, month, day);
    }

    public LocalDateTime getLocalDateTime() {
        return LocalDateTime.of(
                getExtractDateAsLocalDate(),
                LocalTime.parse(
                        EXTRACT_TIME(),
                        DateTimeFormatter.ofPattern("HHmm")
                )
        );
    }
}
