package com.medilabo.assessment.exception;

public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String serviceName, Throwable cause) {
        super("Service " + serviceName + " indisponible, réessayez plus tard", cause);
    }
}
