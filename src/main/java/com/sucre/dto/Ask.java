package com.sucre.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * @Author: deyi
 * @Date: 2025/12/2 23:08
 * @Version 1.0
 */
@Data
public class Ask {
    private BigDecimal price;
    private String size;
}
