/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.cer;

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
 *  Reserved field 8 X N/A RSID – See note (6)
 *  Spare 5
 * @author supershaun
 */
public enum ChangeEnRouteEnum {
    RECORD_ID, LOCATION, TRAIN_CATEGORY, TRAIN_IDENTITY, HEADCODE, COURSE_IND, TRAIN_SERVICE_CODE, PORTION_ID, POWER_TYPE, TIMING_LOAD, SPEED, 
    OPERATING_CHARS, SEATING_CLASS, SLEEPERS, RESERVATIONS, CONNECTION_IND, CATERING, BRANDING, UIC_CODE, TRACTION, RESERVED, SPARE
}
