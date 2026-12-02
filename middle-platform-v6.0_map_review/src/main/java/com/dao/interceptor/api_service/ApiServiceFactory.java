package com.dao.interceptor.api_service;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.dao.interceptor.api_service.oauth.OAuthOkClient;
import com.dao.interceptor.api_service.oauth.RetrofitOAuthConsumer;
import com.dao.interceptor.api_service.serializer.IdDeserializer;
import com.dao.interceptor.api_service.serializer.NameDeserializer;
import com.squareup.okhttp.Interceptor;
import com.squareup.okhttp.OkHttpClient;
import retrofit.RestAdapter;
import retrofit.client.OkClient;
import retrofit.converter.GsonConverter;

import java.text.DateFormat;
import java.util.concurrent.TimeUnit;

public class ApiServiceFactory {

    /**
     * 构建api服务
     * @param clazz
     * @param endPoint
     * @param timeOut
     * @return
     */
    public static Object apiService(Class clazz, String endPoint, long timeOut) {
        return new Builder<>(clazz, endPoint, timeOut).build();
    }

    private ApiServiceFactory() {
        throw new AssertionError("Can't instantiate");
    }

    public static class Builder<T> {

        private final Class<T> type;
        private final String endpoint;
        private final GsonBuilder gsonBuilder;
        private OkHttpClient client;
        private RetrofitOAuthConsumer oauthConsumer;

        public Builder(Class<T> type, String endpoint) {
            this.type = type;
            this.endpoint = endpoint;
            this.gsonBuilder = new GsonBuilder()
                    .setDateFormat(DateFormat.FULL);
            this.client = getDefaultClient();
            this.oauthConsumer = null;
        }

        /**
         * 构建Builder
         * @param type
         * @param endpoint
         * @param timeOutSecond
         */
        public Builder(Class<T> type, String endpoint,long timeOutSecond) {
            this.type = type;
            this.endpoint = endpoint;
            this.gsonBuilder = new GsonBuilder()
                    .setDateFormat(DateFormat.FULL);
            this.client = getOkHttpClientByTimeOut(timeOutSecond);
            this.oauthConsumer = null;
        }

        public Builder<T> oAuthenticate(String consumerKey, String consumerSecret) {
            this.oauthConsumer = new RetrofitOAuthConsumer(consumerKey, consumerSecret);
            return this;
        }

        public <E extends Enum<E>> Builder<T> registerNameDeserializer(Class<E> clz) {
            return registerDeserializer(clz, new NameDeserializer<>(clz));
        }

        public <E extends Enum<E>> Builder<T> registerIdDeserializer(Class<E> clz) {
            return registerDeserializer(clz, new IdDeserializer<>(clz));
        }

        public <E> Builder<T> registerDeserializer(Class<E> clz, JsonDeserializer<E> deserializer) {
            gsonBuilder.registerTypeAdapter(clz, deserializer);
            return this;
        }

        public <E> Builder<T> addNetworkInterceptor(Interceptor interceptor) {
            client.networkInterceptors().add(interceptor);
            return this;
        }

        public <E> Builder<T> addInterceptor(Interceptor interceptor) {
            client.interceptors().add(interceptor);
            return this;
        }

        private static OkHttpClient getDefaultClient() {
            OkHttpClient client = new OkHttpClient();
            client.setConnectTimeout(15L, TimeUnit.SECONDS);
            client.setReadTimeout(5L, TimeUnit.MINUTES);
            client.interceptors().add(new AddCookiesInterceptor());
            client.interceptors().add(new ReceivedCookiesInterceptor());
            return client;
        }

        /**
         * 根据超时时间构建okHttpClient
         * @param timeOutSeconds
         * @return
         */
        private static OkHttpClient getOkHttpClientByTimeOut(long timeOutSeconds) {
            OkHttpClient client = new OkHttpClient();
            client.setConnectTimeout(timeOutSeconds, TimeUnit.SECONDS);
            client.setReadTimeout(timeOutSeconds, TimeUnit.SECONDS);
            client.interceptors().add(new AddCookiesInterceptor());
            client.interceptors().add(new ReceivedCookiesInterceptor());
            return client;
        }

        public T build() {
            RestAdapter.Builder builder = new RestAdapter.Builder()
                    .setEndpoint(endpoint)
                    .setLogLevel(RestAdapter.LogLevel.NONE)
                    .setConverter(new GsonConverter(gsonBuilder.create()));

            if (oauthConsumer != null) {
                builder.setClient(new OAuthOkClient(client, oauthConsumer));
            } else {
                builder.setClient(new OkClient(client));
            }

            return builder.build().create(type);
        }
    }
}
