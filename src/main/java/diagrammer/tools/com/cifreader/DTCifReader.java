/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */
package diagrammer.tools.com.cifreader;

import diagrammer.tools.com.cifreader.pipeline.DirectoryScanner;
import diagrammer.tools.com.cifreader.pipeline.UpdateImportProducerConsumer;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class DTCifReader {

    public static void main(String[] args) {        
        // Full Import
        //FullImportProducerConsumer fipc = new FullImportProducerConsumer();
        
        //fipc.run();

        // Updates
        
        DirectoryScanner ds = new DirectoryScanner();
        
        List<UpdateImportProducerConsumer> jobs = ds.run();
        
        ExecutorService es = Executors.newFixedThreadPool(3);
        
        for(Runnable pc : jobs) {
            es.submit(pc);
        }
        
        es.shutdown();
        
        try {
            es.awaitTermination(2, TimeUnit.MINUTES);
        } catch (InterruptedException ex) {
            System.getLogger(DTCifReader.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
        }
    }
}
