/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.pipeline;

import diagrammer.tools.com.cifreader.CIFReaderConfig;
import diagrammer.tools.com.cifreader.DTCifReaderMode;
import diagrammer.tools.com.cifreader.ProducerConsumerConfig;
import java.io.File;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 *
 * @author supershaun
 */
public class DirectoryScanner {

    public List<UpdateImportProducerConsumer> run() {
        
        final DTCifReaderMode MODE = DTCifReaderMode.valueOf(CIFReaderConfig.get("dt.cifreader.run.mode"));
        final String TARGET_PATH = CIFReaderConfig.get("dt.cifreader.ciffile.target.path");
        final String FULLFILE_PATH = TARGET_PATH + CIFReaderConfig.get("dt.cifreader.ciffile.full.path");
        final String UPDATEFILE_PATH = TARGET_PATH + CIFReaderConfig.get("dt.cifreader.ciffile.update.path");
        final int MAX_FILES = Integer.parseInt(CIFReaderConfig.get("dt.cifreader.maxfiles"));
        
        List<String> fileNames = Stream.
                of(
                    new File(UPDATEFILE_PATH).listFiles()
                ).
                filter(
                        (file) -> file.isFile()
                ).
                map(File::getName).
                filter(
                        (fileName) -> fileName.matches("^\\d{8}_\\d{4}-Update(?:Mon|Tue|Wed|Thu|Fri|Sat|Sun)CIF$")
                ).
                limit(
                        MAX_FILES
                ).
                sorted().
                collect(Collectors.toList());
        
        // Create a directory for each of these
        fileNames.
                stream().
                map(
                        (t) -> t + ".update"
                ).
                map(
                        (fileName) -> new File(UPDATEFILE_PATH + fileName)
                ).
                forEach(
                        (directory) -> directory.mkdir()
                );
        
        List<UpdateImportProducerConsumer> pc = fileNames.
                stream().
                map(
                        (fileName) -> new ProducerConsumerConfig(UPDATEFILE_PATH + fileName, UPDATEFILE_PATH + "" + fileName + ".update/", MODE, fileName)
                ).
                map(
                        (pathRecord) -> new UpdateImportProducerConsumer(pathRecord)
                ).
                toList();
        
        return pc;
    }
}
