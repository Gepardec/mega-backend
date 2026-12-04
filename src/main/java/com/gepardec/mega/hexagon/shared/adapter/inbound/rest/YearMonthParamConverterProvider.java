package com.gepardec.mega.hexagon.shared.adapter.inbound.rest;

import jakarta.ws.rs.ext.ParamConverter;
import jakarta.ws.rs.ext.ParamConverterProvider;
import jakarta.ws.rs.ext.Provider;

import java.lang.annotation.Annotation;
import java.lang.reflect.Type;
import java.time.YearMonth;

@Provider
public class YearMonthParamConverterProvider implements ParamConverterProvider {
    @Override
    public <T> ParamConverter<T> getConverter(Class<T> rawType, Type genericType,
                                              Annotation[] annotations) {
        if (rawType.equals(YearMonth.class)) {
            return (ParamConverter<T>) new YearMonthParamConverter();
        }
        return null;
    }
}
