/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.fileheader;

/**
 * RECORD LAYOUTS RECORD LAYOUTS CIF End User Specification - Issue 29 Page 13
 * August 2014 4.1. Header Record Field Name Size Format Mandatory Comment
 * Record Identity          2   A   M   value HD 
 * File Mainframe Identity  20  X   M   See note (1)
 * Date of Extract          6   N   M   Format ddmmyy. 
 * Time of Extract          4   N   M   Format hhmm. 24-hour clock 
 * Current-File-Ref         7   X   M   Unique file reference. See note (1)
 * Last-File-Ref            7   X   O   Last file generated ref. See note (1) Blank if this is the first file for this user 
 * Bleed-off/Update Ind     1   A   M   U = update extract, F = full extract 
 * Version                  1   A   M   Version of CIF software, incremented for each significant change. 
 * User Extract Start Date  6   N   M   Format ddmmyy. Today's date if user time window is number of days. See note (2) 
 * User Extract End Date    6   N   M   Format ddmmyy. See note 
 * Spare                    20
 *
 * @author supershaun
 */
public enum FileHeaderEnum {
    RECORD_ID, MAINFRAME_ID, EXTRACT_DATE, EXTRACT_TIME, CURRENT_FILE_REF, LAST_FILE_REF, UPDATE_IND, CIF_VERSION, USER_EXTRACT_STARTDATE, USER_EXTRACT_ENDDATE, SPARE
}
