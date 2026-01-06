/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.scheduleheaderextra;

/**
 *
 * @author supershaun
 */
public record ScheduleHeaderExtraRecord(
        String RECORD,
        String TRACTION_CLASS,
        String UIC_CODE,
        String ATOC_CODE,
        String APPLICABLE_TT,
        String RSID,
        String DATA_SOURCE
        ) {
    
    public ScheduleHeaderExtraRecord() {
        this("", "", "", "", "", "", "");
    }

}
