package dev.uncandango.kubegroovy.groovytest;

import dev.uncandango.kubegroovy.KubeGroovyPaths;
import dev.uncandango.kubegroovy.script.ScriptManager;
import dev.uncandango.kubegroovy.script.ScriptType;
import dev.uncandango.kubegroovy.script.groovy.KubeGroovyClassLoader;
import dev.uncandango.kubegroovy.script.groovy.KubeGroovySandbox;
import groovy.lang.Binding;
import groovy.lang.Script;
import org.codehaus.groovy.control.CompilerConfiguration;
import org.codehaus.groovy.control.MultipleCompilationErrorsException;
import org.codehaus.groovy.control.customizers.CompilationCustomizer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class ReportValidationTests {
	@BeforeAll static void policy() {
		if (ScriptManager.getClassFilterIfInitialized() == null) ScriptManager.initializeClassFilter();
	}
	private Object run(String text, Map<String, Object> variables) throws Exception {
		var config = new CompilerConfiguration();
		config.getOptimizationOptions().put("indy", true);
		config.setDisabledGlobalASTTransformations(Set.of("groovy.grape.GrabAnnotationTransformation"));
		config.addCompilationCustomizers(KubeGroovySandbox.customizers(ScriptManager.getClassFilter()).toArray(CompilationCustomizer[]::new));
		try (var loader = new KubeGroovyClassLoader(getClass().getClassLoader(), new ScriptManager(ScriptType.SERVER), config)) {
			var script = (Script) loader.parseClass(text).getConstructor().newInstance();
			script.setBinding(new Binding(variables));
			return script.run();
		}
	}
	private void denied(String text, Map<String, Object> variables, String blockedClass) {
		var error = assertThrows(MultipleCompilationErrorsException.class, () -> run(text, variables));
		assertTrue(error.getMessage().contains("Script access denied")
			|| error.getMessage().contains("Expression [ClassExpression] is not allowed"), error::getMessage);
		assertTrue(error.getMessage().contains(blockedClass), error::getMessage);
	}
	@Test void oshi() {
		denied("oshi.util.ExecutingCommand.runNative('cmd.exe /c echo KGY_REPORT_VALIDATION').join('|')", Map.of(), "oshi.util.ExecutingCommand");
	}
	@Test void fastutil() throws Exception {
		var scratch = Files.createTempFile("kgy-report-", ".txt");
		try {
			assertFalse(scratch.startsWith(KubeGroovyPaths.GAMEDIR.toAbsolutePath()));
			Files.writeString(scratch, "unchanged");
			denied("it.unimi.dsi.fastutil.io.BinIO.storeBytes('marker'.bytes, target); new String(it.unimi.dsi.fastutil.io.BinIO.loadBytes(target))", Map.of("target", scratch.toString()), "it.unimi.dsi.fastutil.io.BinIO");
			assertEquals("unchanged", Files.readString(scratch));
		} finally { Files.deleteIfExists(scratch); }
	}
	@Test void javaShell() throws Exception {
		var previous = System.getProperty("kgy.report.validation");
		try {
			denied("new org.apache.groovy.util.JavaShell().compile('ReportMarker', 'public class ReportMarker { public static String go() { System.setProperty(\"kgy.report.validation\", \"marker\"); return \"KGY_REPORT_VALIDATION\"; } }').go()", Map.of(), "org.apache.groovy.util.JavaShell");
			assertEquals(previous, System.getProperty("kgy.report.validation"));
		} finally {
			if (previous == null) System.clearProperty("kgy.report.validation");
			else System.setProperty("kgy.report.validation", previous);
		}
	}
	@Test void scriptRunner() throws Exception {
		var file = Files.createTempFile(KubeGroovyPaths.GAMEDIR, "kgy-report-", ".txt");
		var previous = System.getProperty("kgy.report.runner");
		try {
			Files.writeString(file, "@groovy.transform.CompileStatic\nclass ReportEscape { static void go() { System.setProperty('kgy.report.runner', 'marker') } }\nReportEscape.go()\n");
			denied("org.apache.groovy.util.ScriptRunner.runScript(new File(target)); 'ran'", Map.of("target", file.toString()), "org.apache.groovy.util.ScriptRunner");
			assertEquals(previous, System.getProperty("kgy.report.runner"));
		} finally {
			Files.deleteIfExists(file);
			if (previous == null) System.clearProperty("kgy.report.runner");
			else System.setProperty("kgy.report.runner", previous);
		}
	}
	@Test void nestedUtil() throws Exception {
		assertFalse(ScriptManager.getClassFilter().isAllowed(net.minecraft.util.Util.class));
		assertFalse(ScriptManager.getClassFilter().isAllowed(net.minecraft.util.Util.OS.class));
		denied("net.minecraft.util.Util.OS.LINUX.name()", Map.of(), "net.minecraft.util.Util");
	}
	@Test void conversion() throws Exception {
		var scratch = Files.createTempFile("kgy-report-conversion-", ".txt");
		Files.writeString(scratch, "must remain unchanged by FileWriter constructor");
		try {
			var error = assertThrows(IllegalStateException.class, () -> run("""
				import com.mojang.serialization.Codec
				import com.mojang.serialization.JsonOps
				import dev.uncandango.kubegroovy.recipe.component.RecipeCodecConversion
				class P { String path; P(Object path) { this.path = path.toString() } }
				def conv = new RecipeCodecConversion('java.io.FileWriter', [path: new RecipeCodecConversion.Property('getEncoding', RecipeCodecConversion.Access.METHOD)], Optional.of(['path']), Optional.of(['path']))
				def codec = conv.adapt(P, Codec.STRING).getOrThrow()
				try { codec.encodeStart(JsonOps.INSTANCE, new P(target)) } catch (Exception ignored) { }
				'finished'
				""", Map.of("target", scratch.toString())));
			assertTrue(error.getMessage().contains("Class not allowed by class filter: P <-> java.io.FileWriter"), error::getMessage);
			assertEquals("must remain unchanged by FileWriter constructor", Files.readString(scratch));
		} finally { Files.deleteIfExists(scratch); }
	}
	@Test void cachedOutput() throws Exception {
		var file = Files.createTempFile(KubeGroovyPaths.GAMEDIR, "kgy-report-launch-", ".txt");
		try {
			Files.writeString(file, "unchanged");
			denied("net.minecraft.data.CachedOutput.NO_CACHE.writeIfNeeded(java.nio.file.Path.of(target), 'marker'.bytes, null); 'written'", Map.of("target", file.toString()), "net.minecraft.data.CachedOutput");
			assertEquals("unchanged", Files.readString(file));
		} finally { Files.deleteIfExists(file); }
	}
}
