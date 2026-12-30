package pl.fcquests.ink.compiler.ParsedHierarchy;

import pl.fcquests.ink.runtime.StringValue;

public class Text extends ParsedObject {
    private String text;

    public Text(String str) {
        text = str;
    }

    public String getText() {
        return text;
    }

    public void setText(String value) {
        text = value;
    }

    @Override
    public pl.fcquests.ink.runtime.RTObject generateRuntimeObject() {
        return new StringValue(text);
    }

    @Override
    public String toString() {
        return text;
    }
}
