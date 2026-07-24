package com.qanycom.contractdrift.service;

public class UnknownCatalogValueException extends RuntimeException {
    public UnknownCatalogValueException(String message) {
        super(message);
    }
}
