/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.pipeline;

import diagrammer.tools.com.cifreader.cifrecord.fileheader.FileHeaderRecord;
import java.io.File;

/**
 *
 * @author supershaun
 */
public record FileHeaderRecordWithFile(FileHeaderRecord hdRecord, File file) {
    
}
