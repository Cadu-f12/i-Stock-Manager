package com.istock.system.exception;

public class PastilleCategoryNotFound extends RuntimeException {
    public PastilleCategoryNotFound() {
        super("Category not found.");
    }
}
