/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.location;

import java.util.List;
import java.util.Map;

import diagrammer.tools.com.cifreader.cifrecord.AbstractFixedWidthParser;
import diagrammer.tools.com.cifreader.cifrecord.FieldDefinition;

/**
 * RECORD LAYOUTS CIF End User Specification - Issue 29 Page 23 August 2014
 * 4.10. TIPLOC Insert Field Name Size Format Mand -atory Comment Record
 * Identity 2 A M value TI TIPLOC code 7 X M TIPLOC code may be up to 7
 * characters Capitals Identification 2 N M Defines capitalisation of TIPLOC
 * Nalco 6 N M National Location code NLC check character 1 A O TPS Description
 * 26 X O ‘English’ description of location Stanox 5 N M* TOPS location code PO
 * MCP Code 4 N M** Post Office location code. (Not used but may contain
 * historic data) CRS Code 3 A O 16 character description 16 X O description
 * used in CAPRI New TIPLOC 7 Optional - only required for TA actions, will be
 * white space otherwise Spare 1
 *
 *
 * @author supershaun
 */
public class FullLocationParser extends
        AbstractFixedWidthParser<LocationFieldEnum, CIFLocationRecord> {

    private static final List<FieldDefinition<LocationFieldEnum>> FIELDS =
            List.of(
                    new FieldDefinition<>(LocationFieldEnum.ACTION, 2),
                    new FieldDefinition<>(LocationFieldEnum.TIPLOC, 7),
                    new FieldDefinition<>(LocationFieldEnum.CAPS, 2),
                    new FieldDefinition<>(LocationFieldEnum.NALCO, 6),
                    new FieldDefinition<>(LocationFieldEnum.NLC_CHECK, 1),
                    new FieldDefinition<>(LocationFieldEnum.TPS_DESC, 26),
                    new FieldDefinition<>(LocationFieldEnum.STANOX, 5),
                    new FieldDefinition<>(LocationFieldEnum.PO_MCP, 4),
                    new FieldDefinition<>(LocationFieldEnum.CRS, 3),
                    new FieldDefinition<>(LocationFieldEnum.CAPRI_DESC, 16),
                    new FieldDefinition<>(LocationFieldEnum.NEW_TIPLOC, 7),
                    new FieldDefinition<>(LocationFieldEnum.SPARE, 1)
            );

    public FullLocationParser() {
        super(FIELDS, true);
    }

    @Override
    protected CIFLocationRecord buildRecord(
            Map<LocationFieldEnum, String> fieldValues) {
        return new CIFLocationRecord(
                fieldValues.get(LocationFieldEnum.ACTION),
                fieldValues.get(LocationFieldEnum.TIPLOC),
                fieldValues.get(LocationFieldEnum.CAPS),
                fieldValues.get(LocationFieldEnum.NALCO),
                fieldValues.get(LocationFieldEnum.NLC_CHECK),
                fieldValues.get(LocationFieldEnum.TPS_DESC),
                fieldValues.get(LocationFieldEnum.STANOX),
                fieldValues.get(LocationFieldEnum.PO_MCP),
                fieldValues.get(LocationFieldEnum.CRS),
                fieldValues.get(LocationFieldEnum.CAPRI_DESC),
                fieldValues.get(LocationFieldEnum.NEW_TIPLOC).isBlank() ? null : fieldValues.get(LocationFieldEnum.NEW_TIPLOC),
                fieldValues.get(LocationFieldEnum.SPARE));
    }
}
