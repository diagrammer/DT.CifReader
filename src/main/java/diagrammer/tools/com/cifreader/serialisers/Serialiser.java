/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package diagrammer.tools.com.cifreader.serialisers;

/**
 *
 * @author supershaun
 */
public interface Serialiser<T> {

    T write(Record record);
    
}
