package dev.uncandango.kubegroovy.plugin.builtin.wrapper;

import com.mojang.serialization.DataResult;
import dev.uncandango.kubegroovy.typings.Info;
import dev.uncandango.kubegroovy.util.CountingMap;
import dev.uncandango.kubegroovy.util.Lazy;
import dev.uncandango.kubegroovy.util.RegExpKGY;
import dev.uncandango.kubegroovy.util.UtilsGY;
import dev.uncandango.kubegroovy.util.WrappedGY;
import dev.uncandango.kubegroovy.script.annotations.HideFromGY;
import dev.uncandango.kubegroovy.script.bridge.Context;
import net.minecraft.CharPredicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.item.CreativeModeTab;
import org.jspecify.annotations.Nullable;

import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import java.util.regex.Pattern;

@Info("A collection of utilities")
public interface UtilsWrapper {
	@Info("Get a Random, for generating random numbers. Note this will always return the same Random instance")
	static RandomSource getRandom() {
		return UtilsGY.RANDOM;
	}

	@Info("Get a new random with the specified seed")
	static RandomSource newRandom(long seed) {
		return RandomSource.create(seed);
	}

	@Info("Get an immutable empty list")
	static <T> List<T> emptyList() {
		return List.of();
	}

	@Info("Get an immutable empty map")
	static <K, V> Map<K, V> emptyMap() {
		return Map.of();
	}

	@Info("Returns a new mutable list")
	static List<?> newList() {
		return new ArrayList<>();
	}

	@Info("Returns a new mutable map")
	static Map<?, ?> newMap() {
		return new LinkedHashMap<>();
	}

	@Info("Returns a new counting map")
	static CountingMap newCountingMap() {
		return new CountingMap();
	}

	@Info("Returns a regex pattern of the input")
	static Pattern regex(Object s) {
		var pattern = RegExpKGY.wrap(s);
		return pattern == null ? Pattern.compile(s.toString()) : pattern;
	}

	@Info("Returns a regex pattern of the input with the specified flags")
	static Pattern regex(String pattern, int flags) {
		return Pattern.compile(pattern, flags);
	}

	@Info("""
		Returns a Stat of the passed in Identifier.
		Note that this requires the same Identifier to get the same stat, so should not be used unless you want to make your own stat, and are storing an actual Identifier somewhere to access it.
		""")
	static Stat<Identifier> getStat(Identifier id) {
		return Stats.CUSTOM.get(id);
	}

	@Nullable
	@Info("Gets a SoundEvent from the id")
	static SoundEvent getSound(Identifier id) {
		return BuiltInRegistries.SOUND_EVENT.getValue(id);
	}

	@Info("Gets a random object from the list using the passed in random")
	static Object randomOf(Random random, Collection<Object> objects) {
		return randomOf(objects, random::nextInt);
	}

	@Info("Gets a random object from the list using the passed in random source")
	static Object randomOf(RandomSource random, Collection<Object> objects) {
		return randomOf(objects, random::nextInt);
	}

	@HideFromGY
	@Nullable
	static Object randomOf(@Nullable Collection<Object> objects, IntFunction<Integer> nextInt) {
		if (objects == null || objects.isEmpty()) {
			return null;
		}

		int index = nextInt.apply(objects.size());

		if (objects instanceof List<Object> list) {
			return list.get(index);
		}

		return new ArrayList<>(objects).get(index);
	}

	@Info("Gets the current system time, in milliseconds")
	static long getSystemTime() {
		return System.currentTimeMillis();
	}

	@Info("Gets Minecraft's monotonic time in milliseconds, for measuring elapsed time")
	static long getMillis() {
		return Util.getMillis();
	}

	@Info("Gets Minecraft's monotonic time in nanoseconds, for measuring elapsed time")
	static long getNanos() {
		return Util.getNanos();
	}

	@Info("Gets the current Unix epoch time in milliseconds")
	static long getEpochMillis() {
		return Util.getEpochMillis();
	}

	@Info("Formats the current date and time as yyyy-MM-dd_HH.mm.ss without accessing any files")
	static String getFilenameFormattedDateTime() {
		return Util.getFilenameFormattedDateTime();
	}

	@Info("Creates a date and time formatter using the default locale")
	static DateTimeFormatter localizedDateFormatter(FormatStyle style) {
		return Util.localizedDateFormatter(style);
	}

	@Info("Creates a translation key from a prefix and an identifier")
	static String makeDescriptionId(String prefix, @Nullable Identifier id) {
		return Util.makeDescriptionId(prefix, id);
	}

	@Info("Moves a string index by Unicode code points without splitting surrogate pairs")
	static int offsetByCodepoints(String input, int position, int offset) {
		return Util.offsetByCodepoints(input, position, offset);
	}

	@Info("Lowercases a name and replaces characters rejected by the predicate with underscores")
	static String sanitizeName(String value, CharPredicate isAllowedChar) {
		return Util.sanitizeName(value, isAllowedChar);
	}

	@Info("Returns the message of the deepest cause of an error")
	static String describeError(Throwable error) {
		return Util.describeError(error);
	}

	@Info("Creates a value using the supplied factory")
	static <T> T make(Supplier<T> factory) {
		return Util.make(factory);
	}

	@Info("Initializes a value using the consumer and returns that same value")
	static <T> T make(T value, Consumer<? super T> initializer) {
		return Util.make(value, initializer);
	}

	@Info("Creates a new map by transforming each value in the input map")
	static <K, V, R> Map<K, R> mapValues(Map<K, V> map, Function<? super V, R> mapper) {
		return Util.mapValues(map, mapper);
	}

	@Info("Checks whether each row of a grid is horizontally symmetrical")
	static <T> boolean isSymmetrical(int width, int height, List<T> values) {
		return Util.isSymmetrical(width, height, values);
	}

	@Info("Calculates a capacity grown by half, at least as large as the requested minimum")
	static int growByHalf(int currentSize, int minimumSize) {
		return Util.growByHalf(currentSize, minimumSize);
	}

	@Info("Validates a list's size, returning a DataResult with Minecraft's size error when it differs")
	static <T> DataResult<List<T>> fixedSize(List<T> list, int size) {
		return Util.fixedSize(list, size);
	}

	@Info("Gets a random element from an array using the supplied random source")
	static <T> T getRandom(T[] array, RandomSource random) {
		return Util.getRandom(array, random);
	}

	@Info("Gets a random integer from an array using the supplied random source")
	static int getRandom(int[] array, RandomSource random) {
		return Util.getRandom(array, random);
	}

	@Info("Gets a random element from a nonempty list using the supplied random source")
	static <T> T getRandom(List<T> list, RandomSource random) {
		return Util.getRandom(list, random);
	}

	@Info("Gets a random element, or an empty Optional for an empty list")
	static <T> Optional<T> getRandomSafe(List<T> list, RandomSource random) {
		return Util.getRandomSafe(list, random);
	}

	@Info("Shuffles the supplied mutable list in place")
	static <T> void shuffle(List<T> list, RandomSource random) {
		Util.shuffle(list, random);
	}

	@Info("Returns a shuffled mutable copy of an array")
	static <T> List<T> shuffledCopy(T[] array, RandomSource random) {
		return Util.shuffledCopy(array, random);
	}

	@Info("Returns a shuffled mutable copy of a list")
	static <T> List<T> shuffledCopy(List<T> list, RandomSource random) {
		return Util.toShuffledList(list.stream(), random);
	}

	@Info("Returns an immutable copy of the list with an element appended")
	static <T> List<T> copyAndAdd(List<T> list, T element) {
		return Util.copyAndAdd(list, element);
	}

	@SafeVarargs
	@Info("Returns an immutable copy of the list with the elements appended")
	static <T> List<T> copyAndAdd(List<T> list, T... elements) {
		return Util.copyAndAdd(list, elements);
	}

	@Info("Returns an immutable copy of the list with an element prepended")
	static <T> List<T> copyAndAdd(T element, List<T> list) {
		return Util.copyAndAdd(element, list);
	}

	@Info("Returns an immutable copy of the map with an entry added or replaced")
	static <K, V> Map<K, V> copyAndPut(Map<K, V> map, K key, V value) {
		return Util.copyAndPut(map, key, value);
	}

	@Info("Checks if the passed in object is an instance of WrappedGY")
	static boolean isWrapped(@Nullable Object o) {
		return o instanceof WrappedGY;
	}

	@Info("Returns a lazy value with the supplier function as its value factory")
	static <T> Lazy<T> lazy(Supplier<T> supplier) {
		return Lazy.of(supplier);
	}

	@Info("Returns a lazy value with the supplier function as its value factory, that will expire after the specified time")
	static <T> Lazy<T> expiringLazy(Supplier<T> supplier, Duration expires) {
		return Lazy.of(supplier, expires);
	}

	@Nullable
	@Info("Returns the creative tab associated with the id")
	static CreativeModeTab findCreativeTab(Identifier id) {
		return UtilsGY.findCreativeTab(id);
	}

	@Info("Runs the provided runnable function in KubeGroovy' background thread and returns its CompletableFuture")
	static CompletableFuture<Void> runAsync(Runnable task) {
		return CompletableFuture.runAsync(task, Util.backgroundExecutor());
	}

	@Info("Runs the provided supplier function in KubeGroovy' background thread and returns its CompletableFuture")
	static CompletableFuture<Object> supplyAsync(Supplier<Object> task) {
		return CompletableFuture.supplyAsync(task, Util.backgroundExecutor());
	}
}
