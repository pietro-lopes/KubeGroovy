package dev.uncandango.kubegroovy.script;

import dev.uncandango.kubegroovy.event.EventGroupWrapper;
import dev.uncandango.kubegroovy.script.groovy.SandboxRuntime;
import groovy.lang.Binding;
import net.minecraft.util.StringUtil;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public record BindingRegistry(KubeGroovyContext context, Binding binding, Map<String, Class<?>> autoimports) {
	public BindingRegistry(KubeGroovyContext context) {
		this(context, context == null ? new Binding() : context.binding, new HashMap<>());
	}

	public ScriptType type() {
		return context.getType();
	}

	public void add(String name, Object value) {
		if (value != null) {
			SandboxRuntime.checkValue(value);
			if (value instanceof Class<?> clazz) {
				autoimports.put("$" + name, clazz);
			}	else if (value instanceof EventGroupWrapper) {
					binding.setVariable("$" + name, value);
				} else {
					if (Character.isUpperCase(name.charAt(0))) {
						binding.setVariable("$" + name, value);
					} else {
						binding.setVariable(name, value);
					}
				}
		}
	}

	/// Resolve the supplier now and skip unavailable values; the script binding bridge does not install a lazy
	/// getter.
	public void addLazy(String name, Supplier<?> supplier) {
		try {
			var value = supplier.get();
			if (value != null) {
				add(name, value);
			}
		} catch (Exception ignored) {
		}
	}
}
