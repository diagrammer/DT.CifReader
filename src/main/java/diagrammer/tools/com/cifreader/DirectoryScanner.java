/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader;

import diagrammer.tools.com.cifreader.pc.ProducerConsumer;
import java.io.File;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 *
 * @author supershaun
 */
public class DirectoryScanner {

    public List<ProducerConsumer> run() {
        final String TARGET_PATH = CIFReaderConfig.get("dt.cifreader.ciffile.target.path");
        final String FULLFILE_PATH = TARGET_PATH + CIFReaderConfig.get("dt.cifreader.ciffile.full.path");
        final String UPDATEFILE_PATH = TARGET_PATH + CIFReaderConfig.get("dt.cifreader.ciffile.update.path");
        final int MAX_FILES = Integer.parseInt(CIFReaderConfig.get("dt.cifreader.maxfiles"));
        
        Set<String> fileNames = Stream.
                of(
                    new File(UPDATEFILE_PATH).listFiles()
                ).
                limit(
                        MAX_FILES
                ).
                filter(
                        (file) -> file.isFile()
                ).
                map(File::getName).
                filter(
                        (fileName) -> fileName.matches("^\\d{8}_\\d{4}-Update(?:Mon|Tue|Wed|Thu|Fri|Sat|Sun)CIF$")
                ).
                collect(Collectors.toSet());
        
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
        
        List<ProducerConsumer> pc = fileNames.
                stream().
                map(
                        (fileName) -> new ProducerConsumerConfig(UPDATEFILE_PATH + fileName, UPDATEFILE_PATH + "" + fileName + ".update/")
                ).
                map(
                        (pathRecord) -> new ProducerConsumer(pathRecord)
                ).
                toList();
        
        return pc;
    }
}
