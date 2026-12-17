package it.slaeditor.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/** JSON App.C: {name,description,type}; aggiunti id e iduser (la tabella UI ha la colonna Id). */
public record Component(@JsonProperty("id") int id, @JsonProperty("name") String name,
                        @JsonProperty("description") String description, @JsonProperty("type") String type,
                        @JsonProperty("iduser") int iduser) { }
