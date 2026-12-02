package com.dao.interceptor.api_service.serializer;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;

import java.lang.reflect.Type;

public class NameDeserializer<E extends Enum<E>> implements JsonDeserializer<E> {

    private final Class<E> enumClass;

    public NameDeserializer(Class<E> enumClass) {
        this.enumClass = enumClass;
    }

    @Override
    public E deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
        E[] es = enumClass.getEnumConstants();
        for (E e : es) {
            if (e.name().equals(json.getAsString().toUpperCase())) {
                return e;
            }
        }
        return null;
    }
}
