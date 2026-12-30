package pl.fcquests.ink.compiler.ParsedHierarchy;

public class IncludedFile extends ParsedObject {
    public final Story includedStory;

    public IncludedFile(Story includedStory) {
        this.includedStory = includedStory;
    }

    @Override
    public pl.fcquests.ink.runtime.RTObject generateRuntimeObject() {
        return null;
    }
}
