package com.sismics.reader.rest.resource;

import org.codehaus.jettison.json.JSONException;
import java.util.ArrayList;
import java.util.List;

public class CommandInvoker {
    private List<Command<?>> commandQueue = new ArrayList<>();

    public void addCommand(Command<?> command) {
        commandQueue.add(command);
    }

    public void executeAll() throws JSONException {
        for (Command<?> command : commandQueue) {
            command.execute();
        }
    }
}

