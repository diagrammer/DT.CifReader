/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.exceptions;

/**
 *
 * @author supershaun
 */
public class MalformedCIFRecordException extends RuntimeException {

    private final String line;

    public MalformedCIFRecordException(String line, String message) {
        super(message);
        this.line = line;
    }

    public MalformedCIFRecordException(
            String line,
            String message,
            Throwable cause) {

        super(message, cause);
        this.line = line;
    }

    public String getLine() {
        return line;
    }
}
