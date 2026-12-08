package dev.uncandango.kubegroovy.plugin;

import dev.uncandango.kubegroovy.script.KubeGroovyContext;
import dev.uncandango.kubegroovy.script.type.TypeInfo;

import java.util.stream.Stream;

@FunctionalInterface
public interface TypeSuggestionProvider {
	Stream<String> getSuggestions(KubeGroovyContext cx, TypeInfo typeInfo);
}
