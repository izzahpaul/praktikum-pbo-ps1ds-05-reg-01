package com.sakuraonsen.web.dto;

public record CheckOutRequest(
        boolean confirmUnpaid
) {
}
