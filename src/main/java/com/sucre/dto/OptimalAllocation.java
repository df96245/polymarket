package com.sucre.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class OptimalAllocation {
    public final int ta; // YES 数量
    public final int tb; // NO 数量
    public final BigDecimal returnRate;
    public final String log;

    public OptimalAllocation(int ta, int tb, BigDecimal returnRate, String log) {
        this.ta = ta;
        this.tb = tb;
        this.returnRate = returnRate;
        this.log = log;
    }
}