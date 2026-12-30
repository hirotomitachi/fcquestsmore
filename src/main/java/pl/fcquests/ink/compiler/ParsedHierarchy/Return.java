package pl.fcquests.ink.compiler.ParsedHierarchy;

import pl.fcquests.ink.compiler.RuntimeUtils;
import pl.fcquests.ink.runtime.Container;
import pl.fcquests.ink.runtime.ControlCommand;
import pl.fcquests.ink.runtime.Void;

public class Return extends ParsedObject {
    public Expression returnedExpression;

    public Return(Expression returnedExpression) {
        if (returnedExpression != null) {
            this.returnedExpression = addContent(returnedExpression);
        }
    }

    public Return() {
        this(null);
    }

    @Override
    public pl.fcquests.ink.runtime.RTObject generateRuntimeObject() {
        Container container = new Container();

        if (returnedExpression != null) {
            RuntimeUtils.addContent(container, returnedExpression.getRuntimeObject());
        } else {
            RuntimeUtils.addContent(container, ControlCommand.CommandType.EvalStart);
            RuntimeUtils.addContent(container, new Void());
            RuntimeUtils.addContent(container, ControlCommand.CommandType.EvalEnd);
        }

        RuntimeUtils.addContent(container, ControlCommand.CommandType.PopFunction);

        return container;
    }
}
