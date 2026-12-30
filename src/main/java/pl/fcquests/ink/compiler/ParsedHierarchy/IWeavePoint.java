package pl.fcquests.ink.compiler.ParsedHierarchy;

import pl.fcquests.ink.runtime.Container;

public interface IWeavePoint {
    int getIndentationDepth();

    Container getRuntimeContainer();

    java.util.List<ParsedObject> getContent();

    String getName();

    Identifier getIdentifier();
}
