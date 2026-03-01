/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.scheduleheaderextra;

/**
 *RECORD LAYOUTS
Record Identity             2 A M value BX
Traction Class              4 A n/a PREF-TRACT. Not used
UIC Code                    5 N O UIC-CODE - See note (1)
ATOC Code                   2 A M ATOC-CODE – See Appendix A
Applicable Timetable Code   1 A M ATS-CODE – See Appendix A
Reserved field              8 X n/a RSID – See note (2)
Reserved field              1 A n/a Data source – See note (3)
Spare                       57
 * 
 * 
 * @author supershaun
 */
public enum ScheduleHeaderExtraFieldEnum {
     RECORD, TRACTION_CLASS, UIC_CODE, ATOC_CODE, APPLICABLE_TT, RSID, DATA_SOURCE, SPARE
}
