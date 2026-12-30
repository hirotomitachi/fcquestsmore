package pl.fcquests.ink.compiler.ParsedHierarchy;

public class Wrap<T extends pl.fcquests.ink.runtime.RTObject> extends ParsedObject {
    private final T objToWrap;

    public Wrap(T objToWrap) {
        this.objToWrap = objToWrap;
    }

    @Override
    public pl.fcquests.ink.runtime.RTObject generateRuntimeObject() {
        return objToWrap;
    }

    public static class Glue extends Wrap<pl.fcquests.ink.runtime.Glue> {
        public Glue(pl.fcquests.ink.runtime.Glue glue) {
            super(glue);
        }
    }

    public static class LegacyTag extends Wrap<pl.fcquests.ink.runtime.Tag> {
        public LegacyTag(pl.fcquests.ink.runtime.Tag tag) {
            super(tag);
        }
    }
}
