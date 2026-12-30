package pl.fcquests.ink.compiler.ParsedHierarchy;

public class TunnelOnwards extends ParsedObject {
    public Divert divertAfter;
    private pl.fcquests.ink.runtime.Divert runtimeDivert;
    private pl.fcquests.ink.runtime.DivertTargetValue runtimeDivertTargetValue;

    @Override
    public pl.fcquests.ink.runtime.RTObject generateRuntimeObject() {
        pl.fcquests.ink.runtime.Container container = new pl.fcquests.ink.runtime.Container();

        pl.fcquests.ink.compiler.RuntimeUtils.addContent(
                container, pl.fcquests.ink.runtime.ControlCommand.CommandType.EvalStart);

        if (divertAfter != null) {
            divertAfter.generateRuntimeObject();
            runtimeDivert = divertAfter.runtimeDivert;
            runtimeDivertTargetValue = new pl.fcquests.ink.runtime.DivertTargetValue();
            pl.fcquests.ink.compiler.RuntimeUtils.addContent(container, runtimeDivertTargetValue);
        } else {
            pl.fcquests.ink.compiler.RuntimeUtils.addContent(container, new pl.fcquests.ink.runtime.Void());
        }

        pl.fcquests.ink.compiler.RuntimeUtils.addContent(
                container, pl.fcquests.ink.runtime.ControlCommand.CommandType.EvalEnd);
        pl.fcquests.ink.compiler.RuntimeUtils.addContent(
                container, pl.fcquests.ink.runtime.ControlCommand.CommandType.PopTunnel);
        return container;
    }

    @Override
    public void resolveReferences(Story context) {
        super.resolveReferences(context);

        if (divertAfter == null) {
            return;
        }

        divertAfter.resolveReferences(context);

        if (divertAfter.isDone() || divertAfter.isEnd()) {
            error("Can't use -> DONE or -> END as tunnel onwards targets", this, false);
            return;
        }

        if (runtimeDivert != null && runtimeDivert.hasVariableTarget()) {
            error(
                    "Since '" + divertAfter.target.getDotSeparatedComponents()
                            + "' is a variable, it shouldn't be preceded by '->' here.",
                    this,
                    false);
            return;
        }

        if (runtimeDivertTargetValue != null && runtimeDivert != null) {
            try {
                runtimeDivertTargetValue.setTargetPath(runtimeDivert.getTargetPath());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
    }
}
