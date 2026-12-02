/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord;

import diagrammer.tools.com.cifreader.exceptions.MalformedCIFRecordException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 *
 * @author supershaun
 * @param <E>
 * @param <R>
 */
public abstract class AbstractFixedWidthParser<E extends Enum<E>, R>
        implements CIFParser<R> {

    private final List<FieldDefinition<E>> fields;
    private final int expectedLineLength;
    private final boolean trimFields;

    protected AbstractFixedWidthParser(
            List<FieldDefinition<E>> fields,
            boolean trimFields) {
        this.fields = List.copyOf(fields);
        this.trimFields = trimFields;

        this.expectedLineLength = this.fields.stream()
                .mapToInt(FieldDefinition::length)
                .sum();
    }

    @Override
    public final R parse(String line) {

        if (!isLineLengthValid(line)) {
            throw new MalformedCIFRecordException(
                    line,
                    "Expected line length: " + expectedLineLength
                    + ", actual: "
                    + (line == null ? "null" : line.length())
            );
        }

        Map<E, String> fieldValues = new LinkedHashMap<>();

        int currentPos = 0;

        for (var field : fields) {
            String value = line.substring(
                    currentPos,
                    currentPos + field.length()
            );

            fieldValues.put(
                    field.field(),
                    trimFields ? value.trim() : value
            );

            currentPos += field.length();
        }

        return buildRecord(fieldValues);
    }

    protected abstract R buildRecord(Map<E, String> fieldValues);

    private boolean isLineLengthValid(String line) {
        return line != null && line.length() == expectedLineLength;
    }
}
