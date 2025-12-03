package edu.prac.configbinder.exceptions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * collects all configuration binding errors and throws them as one exception
 */
public class ConfigBinderException extends RuntimeException {
    private final List<String> messages = new ArrayList<>();

    public void add(String msg) {
        messages.add(msg);
    }

    public boolean hasErrors() {
        return !messages.isEmpty();
    }

    // read-only view of all collected messages
    public List<String> getMessages() {
        return Collections.unmodifiableList(messages);
    }

    @Override
    public String getMessage() {
        return String.join("; ", messages);
    }
}
