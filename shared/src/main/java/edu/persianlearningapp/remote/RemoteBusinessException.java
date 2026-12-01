
package edu.persianlearningapp.remote;

import java.util.Objects;

public final class RemoteBusinessException extends Exception {

    private static final long serialVersionUID = 1L;

    private final RemoteFailureTypeEnum failureType;

    public RemoteBusinessException(
            RemoteFailureTypeEnum failureType,
            String message) {

        super(Objects.requireNonNull(message, "message"),
                null, false, false);

        this.failureType = Objects.requireNonNull(
                failureType, "failureType");
    }

    public RemoteFailureTypeEnum getFailureType() {
        return failureType;
    }
}
