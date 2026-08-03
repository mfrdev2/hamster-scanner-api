package com.kiosk.hamster.exception;

import org.springframework.http.HttpStatus;

public class HamsterScannerException extends RuntimeException {

    private final int errorCode;
    private final HttpStatus httpStatus;

    public HamsterScannerException(String message) {
        super(message);
        this.errorCode = 500;
        this.httpStatus = HttpStatus.INTERNAL_SERVER_ERROR;
    }

    public HamsterScannerException(String message, int errorCode) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = resolveHttpStatus(errorCode);
    }

    public HamsterScannerException(String message, int errorCode, HttpStatus httpStatus) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }

    public HamsterScannerException(String message, Throwable cause, int errorCode, HttpStatus httpStatus) {
        super(message, cause);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }

    public int getErrorCode() {
        return errorCode;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public static HttpStatus resolveHttpStatus(int nBioErrorCode) {
        switch (nBioErrorCode) {
            case 513: // USER_CANCEL
            case 515: // CAPTURE_TIMEOUT
                return HttpStatus.REQUEST_TIMEOUT;
            case 257: // DEVICE_OPEN_FAIL
            case 261: // DEVICE_NOT_OPENED
            case 267: // DEVICE_LOST_DEVICE
                return HttpStatus.SERVICE_UNAVAILABLE;
            case 260: // DEVICE_ALREADY_OPENED
            case 409: // BUSY
                return HttpStatus.CONFLICT;
            case 1:   // INVALID_HANDLE
            case 2:   // INVALID_POINTER
            case 3:   // INVALID_TYPE
            case 23:  // INVALID_TEMPLATE
                return HttpStatus.BAD_REQUEST;
            default:
                return HttpStatus.INTERNAL_SERVER_ERROR;
        }
    }
}
