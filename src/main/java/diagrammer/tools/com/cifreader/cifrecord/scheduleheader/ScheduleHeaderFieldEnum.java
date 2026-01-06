/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.scheduleheader;

/**
 *RECORD LAYOUTS

Record Identity             2 A M value BS
Transaction Type            1 A M N = new, D = delete, R = Revise. See note (1)
Train UID                   6 X (annnnn) M UNIQUE-ID - See note (2)
Date Runs From              6 N M Format yymmdd.
Date Runs To                6 N T Format yymmdd.
Days Run                    7 N T DAYS - See note (3)
Bank Holiday Running        1 A O BHX – See Appendix A
Train Status                1 A T STATUS - See Appendix A
Train Category              2 X T CATEGORY - See Appendix A
Train Identity              4 X (nxnn) T TRAIN-IDENTITY. Format nxnn. See note (8) This is the TID, also referred to as headcode (not to confused with operator-controlled NRS headcode below)
Headcode                    4 N O HEADCODE - See Appendix A NRS headcode, designated by train operator, not to confused with TID above.
Course Indicator            1 N M COURSE-IND. Not used to convey data but value ‘1’ always populated.
Train Service Code          8 N T SERVICE-CODE – See note (4)
Portion Id                  1 X O BUSSEC - See Appendix A and note (7)
Power Type                  3 X T POWER-TYPE - See Appendix A
Timing Load                 4 X O TIMING-LOAD - See Appendix A Mandatory for train schedules.
Speed                       3 N T SPEED – See note (5)
Operating Characteristics   6 A O OPER-CHARS - 6 x 1 - See Appendix A
Seating Class               1 A O CLASS - See Appendix A
Sleepers                    1 A O SLEEPERS - See Appendix A
Reservations                1 A O RESERVATIONS - See Appendix A
Connection Indicator        1 A n/a CONNECT-IND. Not used
Catering Code               4 A O CATERING - 4 x 1 - See Appendix A
Service Branding            4 A O SERVICE-BRAND - 4 x 1 - See Appendix A
Spare                       1
STP Indicator               1 A M* space - if non overlay user.
C - STP Cancellation of Permanent schedule
N - New STP schedule (not an overlay)
O - STP overlay of Permanent schedule
P - Permanent
 * 
 * 
 * @author supershaun
 */
public enum ScheduleHeaderFieldEnum {
    RECORD_ID, ACTION, TRAIN_UID, START_DATE, END_DATE, DAYS_RUN, BHX, TRAIN_STATUS, TRAIN_CATEGORY, TRAIN_IDENTITY, HEADCODE, COURSE_IND, TRAIN_SERVICE_CODE, 
    PORTION_ID, POWER_TYPE, TIMING_LOAD, SPEED, OPERATING_CHARS, SEATING_CLASS, SLEEPERS, RESERVATIONS, CONNECTION_IND, CATERING, BRANDING, SPARE, STP_INDICATOR
}
