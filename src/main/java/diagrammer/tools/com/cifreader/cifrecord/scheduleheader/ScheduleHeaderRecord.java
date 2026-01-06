/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.scheduleheader;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 *
 * @author supershaun
 */

public record ScheduleHeaderRecord(
        @JsonProperty("record_id") String RECORD_ID, 
        @JsonProperty("action") String ACTION, 
        @JsonProperty("uid") String TRAIN_UID, 
        @JsonProperty("startDate") String START_DATE, 
        @JsonProperty("endDate") String END_DATE, 
        @JsonProperty("daysRun") String DAYS_RUN, 
        @JsonProperty("bhx") String BHX, 
        @JsonProperty("trainStatus") String TRAIN_STATUS, 
        @JsonProperty("trainCat")String TRAIN_CATEGORY, 
        @JsonProperty("wttid") String TRAIN_IDENTITY, 
        @JsonProperty("headcode")String HEADCODE, 
        @JsonProperty("courseInd") String COURSE_IND, 
        @JsonProperty("tsc") String TRAIN_SERVICE_CODE,
        @JsonProperty("portion") String PORTION_ID, 
        @JsonProperty("pwr") String POWER_TYPE, 
        @JsonProperty("tload") String TIMING_LOAD, 
        @JsonProperty("speed") String SPEED, 
        @JsonProperty("opsChars") String OPERATING_CHARS, 
        @JsonProperty("seatingClass") String SEATING_CLASS, 
        @JsonProperty("sleepers") String SLEEPERS, 
        @JsonProperty("ressies") String RESERVATIONS, 
        @JsonProperty("connection") String CONNECTION_IND, 
        @JsonProperty("catering") String CATERING, 
        @JsonProperty("branding") String BRANDING, 
        @JsonProperty("spare") String SPARE, 
        @JsonProperty("stp") String STP_INDICATOR
        ) {
    
    public ScheduleHeaderRecord() {
        this("", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "", "");
    }

}
