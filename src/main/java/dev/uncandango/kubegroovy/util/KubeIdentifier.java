package dev.uncandango.kubegroovy.util;

import com.mojang.serialization.Codec;
import dev.uncandango.kubegroovy.codec.KubeGroovyCodecs;
import net.minecraft.resources.Identifier;

import java.util.function.UnaryOperator;


/// Treat unqualified registry argument strings as kubegroovy identifiers rather than minecraft identifiers.
public record KubeIdentifier(Identifier wrapped) {
	public static final Codec<KubeIdentifier> CODEC = KubeGroovyCodecs.KubeGroovy_ID.xmap(KubeIdentifier::new, KubeIdentifier::wrapped);

	public static KubeIdentifier wrap(Object from) {
		return new KubeIdentifier(ID.kgy(from));
	}

	@Override
	public String toString() {
		return wrapped.toString();
	}

	public KubeIdentifier withPath(String path) {
		return new KubeIdentifier(wrapped.withPath(path));
	}

	public KubeIdentifier withPath(UnaryOperator<String> path) {
		return new KubeIdentifier(wrapped.withPath(path));
	}
}
