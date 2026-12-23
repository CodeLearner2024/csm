package com.clubsport;

import java.math.BigDecimal;

public record DashboardStats(
        long memberCount,
        BigDecimal totalContributed,
        BigDecimal amountOwed,
        BigDecimal openAssistanceTotal,
        long openEventCount) {

    public static DashboardStats empty() {
        return new DashboardStats(0, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 0);
    }
}
