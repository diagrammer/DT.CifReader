/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.pipeline;

import java.util.List;

/**
 *
 * @author supershaun
 */
public record DirectoryScanResult(
        List<CIFImporter> jobs,
        int filesDiscovered,
        int filesEligible,
        int filesValidated,
        boolean sequenceInterrupted,
        boolean fileLimitReached) {

    public boolean isPartial() {
        return sequenceInterrupted || fileLimitReached;
    }

}
