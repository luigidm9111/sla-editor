package it.slaeditor.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/** JSON App.C: {control,controldesc,controlname,hreatid [sic],id,minrisk,stride,threatdesc,threatname} + estensioni. */
public record Control(@JsonProperty("control") String control, @JsonProperty("controldesc") String controldesc,
                      @JsonProperty("controlname") String controlname, @JsonProperty("hreatid") Integer hreatid,
                      @JsonProperty("id") int id, @JsonProperty("minrisk") int minrisk,
                      @JsonProperty("stride") String stride, @JsonProperty("threatdesc") String threatdesc,
                      @JsonProperty("threatname") String threatname,
                      @JsonProperty("threatid") Integer threatid,
                      @JsonProperty("familyId") String familyId, @JsonProperty("familyName") String familyName,
                      @JsonProperty("supplemental") String supplemental,
                      @JsonProperty("baseline") String baseline,
                      @JsonProperty("risk") String risk, @JsonProperty("required") Boolean required) {
    public Control withRisk(String r, boolean req) {
        return new Control(control, controldesc, controlname, hreatid, id, minrisk, stride, threatdesc, threatname,
                threatid, familyId, familyName, supplemental, baseline, r, req);
    }
}
