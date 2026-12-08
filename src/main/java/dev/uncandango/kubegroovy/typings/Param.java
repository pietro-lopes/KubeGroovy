package dev.uncandango.kubegroovy.typings;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;


/// Match parameter documentation to method parameters by declaration order unless a name override is supplied.
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({})
public @interface Param {
	String name() default "";

	String value() default "";
}
