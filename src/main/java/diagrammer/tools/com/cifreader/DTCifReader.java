/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */
package diagrammer.tools.com.cifreader;

import diagrammer.tools.com.cifreader.pipeline.DirectoryScannerUpdatedPC;
import diagrammer.tools.com.cifreader.pipeline.UpdateImporter;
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
        
        DirectoryScannerUpdatedPC ds = new DirectoryScannerUpdatedPC();
        
        List<UpdateImporter> jobs = ds.run();
        
        ExecutorService es = Executors.newFixedThreadPool(1);
        
        for(Runnable pc : jobs) {
            es.submit(pc);
        }
        
        es.shutdown();
        
        try {
            es.awaitTermination(2, TimeUnit.MINUTES);
        } catch (InterruptedException ex) {
            System.getLogger(DTCifReader.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
            Thread.currentThread().interrupt();
        }
    }
}
