package com.istock.system.exception;

public class PastilleCategoryAlreadyExists extends RuntimeException {
    public PastilleCategoryAlreadyExists() {
        super("Category already exists or uses a reserved name.");
    }
}
