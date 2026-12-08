package dev.uncandango.kubegroovy.typings;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;


/// Declare the types a boolean-returning method guarantees for its receiver when it returns true.
@Documented
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.METHOD)
public @interface ThisIs {
	Class<?>[] value() default {};

	Class<?>[] classes() default {};

	
	/**
	 * Use class-name strings for client-only types so annotation scanning on a dedicated server does not load
	 * those classes.
	 */
	String[] classNames() default {};
}
