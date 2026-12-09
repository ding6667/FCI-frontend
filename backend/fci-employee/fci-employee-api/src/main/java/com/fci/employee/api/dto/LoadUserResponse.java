package com.fci.employee.api.dto;

public record LoadUserResponse(String code, String message, RemoteUser data) {
}