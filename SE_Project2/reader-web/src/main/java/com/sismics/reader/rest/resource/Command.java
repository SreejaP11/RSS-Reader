package com.sismics.reader.rest.resource;

import org.codehaus.jettison.json.JSONException;

public interface Command<T> {
    T execute() throws JSONException;
}