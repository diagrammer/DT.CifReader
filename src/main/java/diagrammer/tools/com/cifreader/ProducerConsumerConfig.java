/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader;

import diagrammer.tools.com.cifreader.pipeline.OutputPaths;
import diagrammer.tools.com.cifreader.audit.HashAuditRegistry;

/**
 *
 * @author supershaun
 */
public record ProducerConsumerConfig(String inputPath, String outputPath, DTCifReaderMode mode, String threadSuffix, HashAuditRegistry registry) {
    public OutputPaths createOutputPaths() {        
        return new OutputPaths(outputPath() + CIFReaderConfig.get("output.header.csv"), 
                outputPath() + CIFReaderConfig.get("output.location.csv"), 
                outputPath() + CIFReaderConfig.get("output.schedule.csv"),
                outputPath() + CIFReaderConfig.get("output.schedule.delete.csv"),
                outputPath() + CIFReaderConfig.get("output.events.csv")
        );
    }
}
