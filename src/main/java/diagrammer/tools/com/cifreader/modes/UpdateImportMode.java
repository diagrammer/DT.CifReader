/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.modes;

import diagrammer.tools.com.cifreader.CifFileType;
import diagrammer.tools.com.cifreader.DTCifReader;
import diagrammer.tools.com.cifreader.audit.CifRepository;
import diagrammer.tools.com.cifreader.pipeline.DirectoryScannerUpdatedReadHDPC;
import diagrammer.tools.com.cifreader.pipeline.CIFImporter;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 *
 * @author supershaun
 */
public class UpdateImportMode implements RunningMode {
    
    private final CifRepository repo;

    public UpdateImportMode(CifRepository repo) {
        this.repo = repo;
    }

    @Override
    public void run() {
        DirectoryScannerUpdatedReadHDPC directoryScanner = new DirectoryScannerUpdatedReadHDPC(repo);

        List<CIFImporter> jobs = directoryScanner.run(CifFileType.UPDATE);

        ExecutorService es = Executors.newFixedThreadPool(2);

        for (Runnable pc : jobs) {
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
