package com.clubsport.cotisations;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public record MonthlyContributionChart(List<String> labels, List<BigDecimal> values) {
    public MonthlyContributionChart {
        labels = List.copyOf(labels);
        values = Collections.unmodifiableList(new ArrayList<>(values));
    }
}
