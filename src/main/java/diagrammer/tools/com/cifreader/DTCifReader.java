/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */
package diagrammer.tools.com.cifreader;

import diagrammer.tools.com.cifreader.pc.ProducerConsumer;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DTCifReader {

    public static void main(String[] args) {       
        //ProducerConsumer pc = new ProducerConsumer();
        
        //pc.run();
        
        DirectoryScanner ds = new DirectoryScanner();
        
        List<ProducerConsumer> jobs = ds.run();
        
        ExecutorService es = Executors.newFixedThreadPool(2);
        
        for(ProducerConsumer pc : jobs) {
            es.submit(pc);
        }
    }
}
