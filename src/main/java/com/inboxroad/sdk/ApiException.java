package com.inboxroad.sdk;

import java.io.IOException;

public final class ApiException extends IOException {
    private final int status;
    private final String responseBody;
    private final String retryAfter;

    ApiException(int status, String responseBody, String retryAfter) {
        super("Inboxroad API returned HTTP " + status);
        this.status = status;
        this.responseBody = responseBody;
        this.retryAfter = retryAfter;
    }

    public int status() { return status; }
    public String responseBody() { return responseBody; }
    public String retryAfter() { return retryAfter; }
}
