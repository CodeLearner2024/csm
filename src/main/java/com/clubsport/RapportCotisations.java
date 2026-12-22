package com.clubsport;

import java.math.BigDecimal;
import java.util.List;

public record RapportCotisations(List<RapportCotisationLigne> lignes, BigDecimal total, int nombreCotisants) {
}
