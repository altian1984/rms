package com.dao.common.exception;

import org.springframework.web.client.RestClientException;

public class WebHookException extends RestClientException {
    private RestClientException restClientException;
    private String body;

    private String code;

    public RestClientException getRestClientException() {
        return restClientException;
    }

    public void setRestClientException(RestClientException restClientException) {
        this.restClientException = restClientException;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
    public WebHookException(String msg, String code,RestClientException restClientException, String body) {
        super(msg);
        this.code = code;
        this.restClientException = restClientException;
        this.body = body;
    }
}
