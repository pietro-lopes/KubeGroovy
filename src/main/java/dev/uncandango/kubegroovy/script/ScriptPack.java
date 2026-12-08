package dev.uncandango.kubegroovy.script;

import java.util.ArrayList;
import java.util.List;


/// Group script files by source directory and namespace so one manager can load multiple script packs.
public class ScriptPack {
	public final ScriptManager manager;
	public final ScriptPackInfo info;
	public final List<ScriptFile> scripts;

	public ScriptPack(ScriptManager m, ScriptPackInfo i) {
		manager = m;
		info = i;
		scripts = new ArrayList<>();
	}
}