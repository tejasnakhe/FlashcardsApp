package org.example.flashcardsapp;

import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import com.google.gson.stream.JsonToken;
import javafx.beans.property.StringProperty;
import javafx.beans.property.SimpleStringProperty;

import java.io.IOException;

public class StringPropertyAdapter extends TypeAdapter<StringProperty> {

    @Override
    public void write(JsonWriter out, StringProperty value) throws IOException {
        if (value == null) {
            out.nullValue();
        } else {
            out.value(value.get()); // Write the actual string value
        }
    }

    @Override
    public StringProperty read(JsonReader in) throws IOException {
        if (in.peek() == JsonToken.NULL) {
            in.nextNull();
            return null;
        } else {
            return new SimpleStringProperty(in.nextString());
        }
    }
}
