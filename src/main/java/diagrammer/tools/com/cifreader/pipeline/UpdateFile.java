/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package diagrammer.tools.com.cifreader.pipeline;

import java.nio.file.Path;

/**
 *
 * @author supershaun
 */
public record UpdateFile(String fileName, Path pathToFile, String hash) {
    
}
