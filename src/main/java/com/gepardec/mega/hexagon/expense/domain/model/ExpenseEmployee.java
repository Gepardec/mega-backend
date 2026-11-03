package com.gepardec.mega.hexagon.expense.domain.model;

import com.gepardec.mega.hexagon.shared.domain.model.Email;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;

/**
 * Snapshot of an employee as the expense context needs it.
 */
public record ExpenseEmployee(UserId id, Email email, ZepUsername zepUsername) {
}
