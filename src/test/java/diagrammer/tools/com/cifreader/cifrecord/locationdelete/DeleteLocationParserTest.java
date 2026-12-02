/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/UnitTests/JUnit5TestClass.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.locationdelete;

import diagrammer.tools.com.cifreader.exceptions.MalformedCIFRecordException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

/**
 *
 * @author supershaun
 */
public class DeleteLocationParserTest {

    public DeleteLocationParserTest() {
    }

    /**
     * Test of buildRecord method, of class DeleteLocationParser.
     */
    @org.junit.jupiter.api.Test
    public void testBuildRecord() {
        String line = "TDSWINDON" + " ".repeat(71);

        assertEquals(80, line.length());

        DeleteLocationParser parser = new DeleteLocationParser();
        DeleteLocationRecord result = parser.parse(line);
    }

    @Test
    void testShortRecord() {

        String line = "TDSWINDON" + " ".repeat(70);

        DeleteLocationParser parser = new DeleteLocationParser();

        var exception = assertThrows(
                MalformedCIFRecordException.class,
                () -> parser.parse(line)
        );

        assertEquals(line, exception.getLine());
    }

}
