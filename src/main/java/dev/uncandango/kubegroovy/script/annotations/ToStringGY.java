package dev.uncandango.kubegroovy.script.annotations;

import dev.uncandango.kubegroovy.script.bridge.Context;

public interface ToStringGY {
	default String toStringGY() {
		var cx = Context.getCurrent();
		return toString();
	}
}
