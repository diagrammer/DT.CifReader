/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.modes;

import diagrammer.tools.com.cifreader.CifFileType;
import diagrammer.tools.com.cifreader.audit.CifRepository;
import diagrammer.tools.com.cifreader.pipeline.DirectoryScanner;
import diagrammer.tools.com.cifreader.pipeline.CIFImporter;
import java.util.List;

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
        DirectoryScanner directoryScanner = new DirectoryScanner(repo);

        List<CIFImporter> jobs = directoryScanner.run(CifFileType.UPDATE);

        for (Runnable job : jobs) {
            job.run();
        }
    }
}
