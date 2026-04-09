package com.dimidev.marketplace.exception;

import org.springframework.http.HttpStatus;

public class ImageDeleteException extends ApiException {

    public ImageDeleteException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }

    public ImageDeleteException(String message, Throwable cause) {
        super(HttpStatus.BAD_REQUEST, message, cause);
    }
}
