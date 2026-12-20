package it.slaeditor.service;

import java.util.List;

/** Provider LLM astratto (selezionato da SLA_AI_PROVIDER). Non espone mai chiavi o URL con credenziali. */
public interface AiProvider {
    record Msg(String role, String content) { }

    /** "openai" | "hermes" | "none" */
    String name();
    boolean configured();
    /** Nome del modello (vuoto per none). */
    String model();
    /** Risposta testuale del modello. Lancia AiException se il provider fallisce. */
    String chat(List<Msg> messages) throws AiException;

    class AiException extends Exception {
        public AiException(String m) { super(m); }
        public AiException(String m, Throwable t) { super(m, t); }
    }
}
