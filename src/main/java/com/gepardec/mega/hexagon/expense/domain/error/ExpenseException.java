package com.gepardec.mega.hexagon.expense.domain.error;

public abstract class ExpenseException extends RuntimeException {

    protected ExpenseException(String message) {
        super(message);
    }
}
