package com.vetassistant.notegeneration;

/** Raised when a SOAP edit contains no actionable section values. */
public class SoapEditInvalidException extends RuntimeException {
    public SoapEditInvalidException() {
        super("SOAP_EDIT_INVALID");
    }
}
