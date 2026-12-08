package dev.uncandango.kubegroovy.typing;

import dev.uncandango.kubegroovy.event.EventGroupWrapper;
import dev.uncandango.kubegroovy.script.ScriptType;

import java.lang.reflect.Modifier;


/**
 * Retain binding names and types without live Minecraft values so typing generation cannot replay or serialize
 * runtime objects.
 */
public record TypingBinding(String name, String typeName, boolean classValue, boolean eventGroup, ScriptType scriptType) {
	public TypingBinding {
		name = name == null ? "" : name;
		typeName = typeName == null || typeName.isBlank() ? Object.class.getName() : typeName;
	}

	public static TypingBinding describe(String name, Object value, ScriptType scriptType) {
		if (name == null || value == null || scriptType == null) {
			return null;
		}

		if (value instanceof Class<?> type) {
			return new TypingBinding(name, type.getName(), true, false, scriptType);
		}

		boolean eventGroup = value instanceof EventGroupWrapper;
		Class<?> type = publicType(value.getClass());
		return new TypingBinding(name, type.getName(), false, eventGroup, scriptType);
	}

	private static Class<?> publicType(Class<?> type) {
		if (Modifier.isPublic(type.getModifiers())) {
			return type;
		}
		for (var iface : type.getInterfaces()) {
			if (Modifier.isPublic(iface.getModifiers())) {
				return iface;
			}
		}
		var parent = type.getSuperclass();
		while (parent != null && !Modifier.isPublic(parent.getModifiers())) {
			parent = parent.getSuperclass();
		}
		return parent == null ? Object.class : parent;
	}
}
