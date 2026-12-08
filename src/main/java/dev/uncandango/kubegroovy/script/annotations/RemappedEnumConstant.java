package dev.uncandango.kubegroovy.script.annotations;

public interface RemappedEnumConstant {
	default String getRemappedEnumConstantName() {
		return toString();
	}
}
