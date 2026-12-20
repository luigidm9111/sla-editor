package it.slaeditor.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** JSON App.C: {descr,idThreat,name,Question,show,Source,stride}. stride = [categoria]  */
public record Threat(@JsonProperty("descr") String descr, @JsonProperty("idThreat") int idThreat,
                     @JsonProperty("name") String name, @JsonProperty("Question") String question,
                     @JsonProperty("show") boolean show, @JsonProperty("Source") String source,
                     @JsonProperty("stride") List<String> stride,
                     @JsonProperty("strideCategory") String strideCategory,
                     @JsonProperty("componentTypes") List<String> componentTypes) { }
