package it.slaeditor.service;

import java.util.List;

/** Predisposizione: nessun provider configurato, l'interfaccia resta pienamente utilizzabile. */
public class NoneAiProvider implements AiProvider {
    public String name() { return "none"; }
    public boolean configured() { return false; }
    public String model() { return ""; }
    public String chat(List<Msg> messages) throws AiException { throw new AiException("assistant not configured"); }
}
