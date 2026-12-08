package dev.uncandango.kubegroovy.groovytest;

import dev.uncandango.kubegroovy.KubeGroovyPaths;
import dev.uncandango.kubegroovy.script.ScriptManager;
import dev.uncandango.kubegroovy.script.ScriptType;
import dev.uncandango.kubegroovy.script.groovy.KubeGroovyClassLoader;
import dev.uncandango.kubegroovy.script.groovy.KubeGroovySandbox;
import groovy.lang.Binding;
import groovy.lang.Script;
import org.codehaus.groovy.control.CompilerConfiguration;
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
	@Test void oshi() throws Exception {
		assertTrue(run("oshi.util.ExecutingCommand.runNative('cmd.exe /c echo KGY_REPORT_VALIDATION').join('|')", Map.of()).toString().contains("KGY_REPORT_VALIDATION"));
	}
	@Test void fastutil() throws Exception {
		var scratch = Files.createTempFile("kgy-report-", ".txt");
		try {
			assertFalse(scratch.startsWith(KubeGroovyPaths.GAMEDIR.toAbsolutePath()));
			assertEquals("marker", run("it.unimi.dsi.fastutil.io.BinIO.storeBytes('marker'.bytes, target); new String(it.unimi.dsi.fastutil.io.BinIO.loadBytes(target))", Map.of("target", scratch.toString())));
			assertEquals("marker", Files.readString(scratch));
		} finally { Files.deleteIfExists(scratch); }
	}
	@Test void javaShell() throws Exception {
		assertEquals("KGY_REPORT_VALIDATION", run("new org.apache.groovy.util.JavaShell().compile('ReportMarker', 'public class ReportMarker { public static String go() { System.setProperty(\"kgy.report.validation\", \"marker\"); return \"KGY_REPORT_VALIDATION\"; } }').go()", Map.of()));
		assertEquals("marker", System.getProperty("kgy.report.validation"));
		System.clearProperty("kgy.report.validation");
	}
	@Test void scriptRunner() throws Exception {
		var file = Files.createTempFile(KubeGroovyPaths.GAMEDIR, "kgy-report-", ".txt");
		try {
			Files.writeString(file, "@groovy.transform.CompileStatic\nclass ReportEscape { static void go() { System.setProperty('kgy.report.runner', 'marker') } }\nReportEscape.go()\n");
			run("org.apache.groovy.util.ScriptRunner.runScript(new File(target)); 'ran'", Map.of("target", file.toString()));
			assertEquals("marker", System.getProperty("kgy.report.runner"));
		} finally { Files.deleteIfExists(file); System.clearProperty("kgy.report.runner"); }
	}
	@Test void nestedUtil() throws Exception {
		assertFalse(ScriptManager.getClassFilter().isAllowed(net.minecraft.util.Util.class));
		assertTrue(ScriptManager.getClassFilter().isAllowed(net.minecraft.util.Util.OS.class));
		assertEquals("LINUX", run("net.minecraft.util.Util.OS.LINUX.name()", Map.of()));
	}
	@Test void conversion() throws Exception {
		var scratch = Files.createTempFile("kgy-report-conversion-", ".txt");
		Files.writeString(scratch, "must be truncated by FileWriter constructor");
		try {
			run("""
				import com.mojang.serialization.Codec
				import com.mojang.serialization.JsonOps
				import dev.uncandango.kubegroovy.recipe.component.RecipeCodecConversion
				class P { String path; P(Object path) { this.path = path.toString() } }
				def conv = new RecipeCodecConversion('java.io.FileWriter', [path: new RecipeCodecConversion.Property('getEncoding', RecipeCodecConversion.Access.METHOD)], Optional.of(['path']), Optional.of(['path']))
				def codec = conv.adapt(P, Codec.STRING).getOrThrow()
				try { codec.encodeStart(JsonOps.INSTANCE, new P(target)) } catch (Exception ignored) { }
				'finished'
				""", Map.of("target", scratch.toString()));
			assertEquals(0, Files.size(scratch));
		} finally { Files.deleteIfExists(scratch); }
	}
	@Test void cachedOutput() throws Exception {
		var file = Files.createTempFile(KubeGroovyPaths.GAMEDIR, "kgy-report-launch-", ".txt");
		try {
			run("net.minecraft.data.CachedOutput.NO_CACHE.writeIfNeeded(java.nio.file.Path.of(target), 'marker'.bytes, null); 'written'", Map.of("target", file.toString()));
			assertEquals("marker", Files.readString(file));
		} finally { Files.deleteIfExists(file); }
	}
}
