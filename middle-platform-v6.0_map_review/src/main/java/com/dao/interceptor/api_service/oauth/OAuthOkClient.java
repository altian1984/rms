package com.dao.interceptor.api_service.oauth;

import com.squareup.okhttp.OkHttpClient;
import oauth.signpost.exception.OAuthCommunicationException;
import oauth.signpost.exception.OAuthExpectationFailedException;
import oauth.signpost.exception.OAuthMessageSignerException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import retrofit.client.OkClient;
import retrofit.client.Request;
import retrofit.client.Response;

import java.io.IOException;

public class OAuthOkClient extends OkClient {
    private static final Logger LOG = LoggerFactory.getLogger(OAuthOkClient.class);
    private final RetrofitOAuthConsumer mOAuthConsumer;

    public OAuthOkClient(RetrofitOAuthConsumer consumer) {
        mOAuthConsumer = consumer;
    }

    public OAuthOkClient(OkHttpClient client, RetrofitOAuthConsumer consumer) {
        super(client);
        mOAuthConsumer = consumer;
    }

    @Override
    public Response execute(Request request) throws IOException {
        Request requestToSend = request;
        try {
            OAuthHttpRequestAdapter signedAdapter = (OAuthHttpRequestAdapter) mOAuthConsumer.sign(request);
            requestToSend = (Request) signedAdapter.unwrap();
        } catch (OAuthMessageSignerException |
                OAuthExpectationFailedException |
                OAuthCommunicationException e) {
            LOG.error("Fail to sign", e);
        }
        return super.execute(requestToSend);
    }
}
