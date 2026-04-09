package com.dimidev.marketplace.exception;

import org.springframework.http.HttpStatus;

public class ImageUploadException extends ApiException {

    public ImageUploadException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }

    public ImageUploadException(String message, Throwable cause) {
        super(HttpStatus.BAD_REQUEST, message, cause);
    }
}
