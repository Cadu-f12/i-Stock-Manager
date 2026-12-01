package com.istock.system.exception;

public class PastilleCategoryInUse extends RuntimeException {
    public PastilleCategoryInUse() {
        super("Remove the pastille links before deleting this category.");
    }
}
