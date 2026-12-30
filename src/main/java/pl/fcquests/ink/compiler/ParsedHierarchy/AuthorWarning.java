package pl.fcquests.ink.compiler.ParsedHierarchy;

public class AuthorWarning extends ParsedObject {
    public String warningMessage;

    public AuthorWarning(String message) {
        warningMessage = message;
    }

    @Override
    public pl.fcquests.ink.runtime.RTObject generateRuntimeObject() {
        warning(warningMessage);
        return null;
    }
}
