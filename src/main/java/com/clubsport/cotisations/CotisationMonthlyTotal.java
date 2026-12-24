package com.clubsport.cotisations;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CotisationMonthlyTotal(LocalDate datePaiement, BigDecimal total) {
}
