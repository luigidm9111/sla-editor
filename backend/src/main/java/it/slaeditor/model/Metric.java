package it.slaeditor.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** JSON App.C: {componenteid,def,formula,id,input1,input2,max,metricdescr,metricname,min,nist,op,outputYES_NO,unit,value} + estensioni. stride = categoria STRIDE del THREAT associato (non della colonna STRIDE grezza dei dati).
 *  input1/input2: numero di input richiesti (0 se non specificato nei dati). */
public record Metric(@JsonProperty("componenteid") int componenteid, @JsonProperty("def") boolean def,
                     @JsonProperty("formula") String formula, @JsonProperty("id") int id,
                     @JsonProperty("input1") int input1, @JsonProperty("input2") int input2,
                     @JsonProperty("max") Integer max, @JsonProperty("metricdescr") String metricdescr,
                     @JsonProperty("metricname") String metricname, @JsonProperty("min") Integer min,
                     @JsonProperty("nist") String nist, @JsonProperty("op") String op,
                     @JsonProperty("outputYES_NO") boolean outputYesNo, @JsonProperty("unit") String unit,
                     @JsonProperty("value") String value,
                     @JsonProperty("defaultValue") String defaultValue,
                     @JsonProperty("validForControls") List<String> validForControls,
                     @JsonProperty("threatname") String threatname, @JsonProperty("threatid") Integer threatid,
                     @JsonProperty("source") String source, @JsonProperty("ccm") String ccm,
                     @JsonProperty("selected") Boolean selected, @JsonProperty("targetValue") String targetValue,
                     @JsonProperty("stride") String stride) {
    public Metric withSelection(boolean sel, String target) {
        return new Metric(componenteid, def, formula, id, input1, input2, max, metricdescr, metricname, min, nist, op,
                outputYesNo, unit, value, defaultValue, validForControls, threatname, threatid, source, ccm, sel, target, stride);
    }
}
