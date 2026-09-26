package com.e_commerce.rest.exception;

public class InsufficientStockException extends RuntimeException{

    public InsufficientStockException (String message) {
        super(message);
    }
}
