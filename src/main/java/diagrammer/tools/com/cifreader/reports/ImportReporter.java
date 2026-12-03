/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package diagrammer.tools.com.cifreader.reports;

/**
 *
 * @author supershaun
 */
public interface ImportReporter {
    void info(String message);
    void warning(String message);
    void error(String message);
}
