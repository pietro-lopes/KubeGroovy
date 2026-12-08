package dev.uncandango.kubegroovy.script.groovy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

public final class SandboxPaths {
	/// Root entries from which the launcher, loader, or start scripts execute code.
	private static final List<String> PROTECTED_ENTRIES = List.of("mods", "libraries", "versions", "user_jvm_args.txt", "run.sh", "run.bat");

	private SandboxPaths() {}

	public static Path verify(Path path, Path root) throws IOException {
		var absoluteRoot = root.toAbsolutePath().normalize();
		var absolute = (path.isAbsolute() ? path : absoluteRoot.resolve(path)).normalize();
		if (!absolute.startsWith(absoluteRoot)) throw new IOException("Path is outside Minecraft directory: " + path);
		for (var entry : PROTECTED_ENTRIES) {
			if (isWithinEntry(absolute, absoluteRoot, entry)) throw new IOException("Path is inside Minecraft " + describe(entry) + ": " + path);
		}
		var realRoot = absoluteRoot.toRealPath();
		var real = resolveRealPath(absolute);
		if (!real.startsWith(realRoot)) throw new IOException("Path escapes Minecraft directory through a link: " + path);
		
		// Deny aliases into protected entries, including when the entry itself is a link.
		for (var entry : PROTECTED_ENTRIES) {
			if (isWithinEntry(real, realRoot, entry) || real.startsWith(resolveRealPath(absoluteRoot.resolve(entry)))) {
				throw new IOException("Path resolves inside Minecraft " + describe(entry) + ": " + path);
			}
		}
		return absolute;
	}

	/// Windows ignores case and trailing dots or spaces, so compare the name the file system would use.
	private static boolean isWithinEntry(Path path, Path root, String entry) {
		if (!path.startsWith(root) || path.getNameCount() == root.getNameCount()) return false;
		var name = path.getName(root.getNameCount()).toString().replaceFirst("[. ]+$", "");
		return name.toLowerCase(Locale.ROOT).equals(entry);
	}

	private static String describe(String entry) {
		return entry.contains(".") ? entry + " file" : entry + " directory";
	}

	
	/// Confine a destination even when the root or destination has not been created yet.
	public static Path verifyWithinRoot(Path path, Path root) throws IOException {
		var absoluteRoot = root.toAbsolutePath().normalize();
		var absolute = (path.isAbsolute() ? path : absoluteRoot.resolve(path)).normalize();
		if (!absolute.startsWith(absoluteRoot)) throw new IOException("Path is outside root directory: " + path);
		if (!resolveRealPath(absolute).startsWith(resolveRealPath(absoluteRoot))) {
			throw new IOException("Path escapes root directory through a link: " + path);
		}
		return absolute;
	}

	private static Path resolveRealPath(Path absolute) throws IOException {
		var ancestor = absolute;
		while (!Files.exists(ancestor, LinkOption.NOFOLLOW_LINKS)) {
			ancestor = ancestor.getParent();
			if (ancestor == null) throw new IOException("No existing ancestor for path: " + absolute);
		}
		return ancestor.toRealPath().resolve(ancestor.relativize(absolute)).normalize();
	}
}
