package pl.fcquests.ink.compiler;

import pl.fcquests.ink.runtime.Container;
import pl.fcquests.ink.runtime.ControlCommand;
import pl.fcquests.ink.runtime.RTObject;

public final class RuntimeUtils {
    private RuntimeUtils() {}

    public static void addContent(Container container, RTObject obj) {
        try {
            container.addContent(obj);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static void addContent(Container container, ControlCommand.CommandType commandType) {
        addContent(container, new ControlCommand(commandType));
    }
}
