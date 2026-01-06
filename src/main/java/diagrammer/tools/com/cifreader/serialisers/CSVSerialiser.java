/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.serialisers;

import com.opencsv.bean.StatefulBeanToCsv;
import com.opencsv.bean.StatefulBeanToCsvBuilder;
import com.opencsv.exceptions.CsvDataTypeMismatchException;
import com.opencsv.exceptions.CsvRequiredFieldEmptyException;
import java.io.StringWriter;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Uses OpenCSV to serialise a Record into a line of CSV
 * @author supershaun
 */
public class CSVSerialiser implements Serialiser {
    private final StringWriter stringWriter;
    private final StatefulBeanToCsv<Record> sbc;
    
    public CSVSerialiser() {
        this.stringWriter = new StringWriter();
        this.sbc = new StatefulBeanToCsvBuilder<Record>(stringWriter)
                .withApplyQuotesToAll(false)
                .withSeparator(com.opencsv.CSVWriter.DEFAULT_SEPARATOR)
                .withOrderedResults(true)
                .build();
    }
    
    @Override
    public String write(Record record) {
        try {
            // Clear out the buffer
            stringWriter.getBuffer().setLength(0);
            
            // Create the CSV entry
            sbc.write(record);
            
            // Materialise into string
            return stringWriter.toString();
        } catch (CsvDataTypeMismatchException ex) {
            Logger.getLogger(CSVSerialiser.class.getName()).log(Level.SEVERE, null, ex);
        } catch (CsvRequiredFieldEmptyException ex) {
            Logger.getLogger(CSVSerialiser.class.getName()).log(Level.SEVERE, null, ex);
        }
        
        return "";
    }
}
