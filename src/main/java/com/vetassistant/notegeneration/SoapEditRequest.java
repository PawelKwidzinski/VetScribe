package com.vetassistant.notegeneration;

/** Clinician edits to one or more SOAP sections; null fields remain unchanged. */
public record SoapEditRequest(String sectionS, String sectionO, String sectionA, String sectionP) {
    public boolean hasEdits() {
        return sectionS != null || sectionO != null || sectionA != null || sectionP != null;
    }
}
