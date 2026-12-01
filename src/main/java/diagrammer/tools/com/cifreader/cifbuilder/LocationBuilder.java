/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifbuilder;

import diagrammer.tools.com.cifreader.cifrecord.CIFParser;
import diagrammer.tools.com.cifreader.cifrecord.location.FullLocationParser;
import diagrammer.tools.com.cifreader.cifrecord.location.CIFLocationRecord;
import diagrammer.tools.com.cifreader.reports.ImportReportCollector;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 *
 * @author supershaun
 */
public class LocationBuilder implements CIFBuilder {

    private final Map<String, CIFParser<CIFLocationRecord>> parsers;
    private final BlockingQueue<CIFLocationRecord> upsertLocationQueue;
    private final ImportReportCollector collector;

    public LocationBuilder(BlockingQueue<CIFLocationRecord> locationQueue, ImportReportCollector collector) {
        this.upsertLocationQueue = locationQueue;
        this.parsers = new HashMap<>();

        // Consistent with other buliders which does need different parsers in case you were wondering why no private final FullLocationParser.
        parsers.put("TI", new FullLocationParser());
        parsers.put("TA", new FullLocationParser());
        parsers.put("TD", new FullLocationParser());

        this.collector = collector;
    }

    @Override
    public boolean addLine(String line) throws InterruptedException {
        String nextState = line.substring(0, 2);
        CIFLocationRecord locRecord;

        switch (nextState) {
            case ("TI"), ("TA"), ("TD") -> {
                locRecord = parsers.get(nextState).parse(line);

                if (locRecord == null) {
                    throw new IllegalStateException(
                            "Unable to parse location record: " + line);
                }

                upsertLocationQueue.put(locRecord);
                collector.recordLocationSeen(locRecord);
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
}
