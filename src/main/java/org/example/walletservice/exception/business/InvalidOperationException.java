package org.example.walletservice.exception.business;

import lombok.Getter;

/**
 * Исключение, выбрасываемое при неверной операции.
 */
@Getter
public class InvalidOperationException extends RuntimeException {

    private final String operationType;

    public InvalidOperationException(String operationType, String message) {
        super(message);
        this.operationType = operationType;
    }
}
