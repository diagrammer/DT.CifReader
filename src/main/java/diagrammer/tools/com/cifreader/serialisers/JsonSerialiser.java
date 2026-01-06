/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.serialisers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Converts any object into a json string.
 * @author supershaun
 */
public class JsonSerialiser implements Serialiser {
    private final ObjectMapper mapper;

    public JsonSerialiser() {
        this.mapper = new ObjectMapper();
    }
    
    @Override
    public String write(Record record) {
        try {
            String json = mapper.writeValueAsString(record);    
            return mapper.writeValueAsString(record);
        } catch (JsonProcessingException ex) {
            Logger.getLogger(JsonSerialiser.class.getName()).log(Level.SEVERE, null, ex);
        }
        
        return "";
    }
}
