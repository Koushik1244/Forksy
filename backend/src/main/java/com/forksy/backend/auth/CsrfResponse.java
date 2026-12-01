package com.forksy.backend.auth;

public record CsrfResponse(String token, String headerName) {
}
