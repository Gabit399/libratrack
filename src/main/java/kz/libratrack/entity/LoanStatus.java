package kz.libratrack.entity;

import java.util.Set;

public enum LoanStatus {
    RESERVED,
    BORROWED,
    OVERDUE,
    RETURNED,
    CANCELLED;

    public static final Set<LoanStatus> ACTIVE = Set.of(RESERVED, BORROWED, OVERDUE);
    public static final Set<LoanStatus> ISSUED = Set.of(BORROWED, OVERDUE);
}
