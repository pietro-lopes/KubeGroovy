package dev.uncandango.kubegroovy.groovytest;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import dev.uncandango.kubegroovy.util.RegistryAccessContainer;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagLoader.EntryWithSource;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TagExportTest {
	private static JsonArray export(List<EntryWithSource> entries) throws Exception {
		var method = RegistryAccessContainer.class.getDeclaredMethod("exportTagEntries", List.class);
		method.setAccessible(true);
		return (JsonArray) method.invoke(null, entries);
	}

	@Test
	void removalsRemainDistinctFromAdditions() throws Exception {
		var item = TagEntry.element(Identifier.parse("minecraft:diamond"));
		var tag = TagEntry.optionalTag(Identifier.parse("c:gems"));
		var result = export(List.of(
			new EntryWithSource(item, "pack"),
			new EntryWithSource(item, "script", true),
			new EntryWithSource(tag, "pack"),
			new EntryWithSource(tag, "script", true)
		));

		assertEquals(JsonParser.parseString("""
			["#c:gems?", "-#c:gems?", "-minecraft:diamond", "minecraft:diamond"]
			"""), result);
	}

	@Test
	void emptyTagsStillExportAsEmptyArrays() throws Exception {
		assertEquals(JsonParser.parseString("[]"), export(List.of()));
	}
}
