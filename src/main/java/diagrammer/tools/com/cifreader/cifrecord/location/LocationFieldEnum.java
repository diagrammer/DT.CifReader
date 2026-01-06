/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package diagrammer.tools.com.cifreader.cifrecord.location;

/**
 *RECORD LAYOUTS
CIF End User Specification - Issue 29 Page 23
August 2014
4.10. TIPLOC Insert
Field Name Size Format Mand
-atory
Comment
    Record Identity             2 A M value TI
    TIPLOC code                 7 X M TIPLOC code may be up to 7 characters
    Capitals Identification     2 N M Defines capitalisation of TIPLOC
    Nalco                       6 N M National Location code
    NLC check character         1 A O
    TPS Description             26 X O ‘English’ description of location
    Stanox                      5 N M* TOPS location code
    PO MCP Code                 4 N M** Post Office location code. (Not used but may contain historic data)
    CRS Code                    3 A O
    16 character description    16 X O description used in CAPRI
    Spare 8
 * 
 * 
 * @author supershaun
 */
public enum LocationFieldEnum {
    ACTION, TIPLOC, CAPS, NALCO, NLC_CHECK, TPS_DESC, STANOX, PO_MCP, CRS, CAPRI_DESC, NEW_TIPLOC, SPARE 
}
