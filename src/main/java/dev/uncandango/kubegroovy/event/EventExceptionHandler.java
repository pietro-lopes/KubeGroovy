package dev.uncandango.kubegroovy.event;

import org.jspecify.annotations.Nullable;

@FunctionalInterface
public interface EventExceptionHandler {
	
	/// Return null to recover from a handler failure, or return the exception to propagate. The handler container
	/// processes EventExit separately.
	@Nullable Throwable handle(KubeEvent event, EventHandlerContainer container, Throwable ex);
}
