package com.example.bank_backend.dto;

import lombok.*;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateAccountRequest {
    private Long customerId;
    private BigDecimal initialDeposit;
}
