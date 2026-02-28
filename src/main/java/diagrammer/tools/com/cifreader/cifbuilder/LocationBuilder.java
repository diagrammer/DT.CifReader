/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifbuilder;

import diagrammer.tools.com.cifreader.cifrecord.locationamend.AmendLocationParser;
import diagrammer.tools.com.cifreader.cifrecord.CIFParser;
import diagrammer.tools.com.cifreader.cifrecord.locationdelete.DeleteLocationParser;
import diagrammer.tools.com.cifreader.cifrecord.location.LocationParser;
import diagrammer.tools.com.cifreader.cifrecord.location.InsertLocationRecord;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 *
 * @author supershaun
 */
public class LocationBuilder implements CIFBuilder {

    private final Map<String, CIFParser> parsers;
    private final BlockingQueue<InsertLocationRecord> locationQueue;
    private final List<InsertLocationRecord> rejectedLocs;
    
    private CIFBuilder nextBuilder;
    
    public LocationBuilder(BlockingQueue<InsertLocationRecord> locationQueue) {
        this.locationQueue = locationQueue;
        this.rejectedLocs = new ArrayList<>();
        this.parsers = new HashMap<>();
        parsers.put("TI", new LocationParser());
        parsers.put("TA", new AmendLocationParser());
        parsers.put("TD", new DeleteLocationParser());
    }

    @Override
    public boolean addLine(String line) {
        String nextState = line.substring(0, 2);
        InsertLocationRecord locRecord = null;

        switch (nextState) {
            case ("TI"), ("TA"), ("TD") -> {
                locRecord = (InsertLocationRecord) parsers.get(nextState).parse(line);
                
                try {
                    boolean recordOffer = locationQueue.offer(locRecord, 500, TimeUnit.MILLISECONDS);
                    
                    if(!recordOffer) {
                        rejectedLocs.add(locRecord);
                    }
                    
                } catch (InterruptedException ex) {
                    Logger.getLogger(LocationBuilder.class.getName()).log(Level.SEVERE, null, ex);
                }
            }
            default -> {
                return false;
            }
        }
        
        return true;
    }

    @Override
    public Set<String> getParsers() {
        return parsers.keySet();
    }

    @Override
    public CIFBuilder getNextBuilder() {
        return nextBuilder;
    }

    @Override
    public void setNextBuilder(CIFBuilder nextBuilder) {
        this.nextBuilder = nextBuilder;
    }    
}
