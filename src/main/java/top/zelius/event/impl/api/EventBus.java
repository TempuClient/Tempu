package top.zelius.event.impl.api;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import top.zelius.event.Event;
import top.zelius.event.impl.EventLink;

/**
 * Dispatches events to registered listeners. A listener method is any method
 * annotated with {@link EventLink} that takes exactly one parameter whose type is
 * the exact class of the posted event.
 */
public class EventBus {

	private final CopyOnWriteArrayList<Object> listeners = new CopyOnWriteArrayList<>();
	private final Map<Class<?>, List<Method>> handlerCache = new ConcurrentHashMap<>();

	public void register(Object listener) {
		listeners.addIfAbsent(listener);
	}

	public void unregister(Object listener) {
		listeners.remove(listener);
	}

	public void post(Event event) {
		for (Object listener : listeners) {
			for (Method handler : handlersOf(listener.getClass())) {
				if (handler.getParameterTypes()[0] == event.getClass()) {
					invoke(listener, handler, event);
				}
			}
		}
	}

	private List<Method> handlersOf(Class<?> listenerClass) {
		return handlerCache.computeIfAbsent(listenerClass, EventBus::findHandlers);
	}

	private static List<Method> findHandlers(Class<?> listenerClass) {
		List<Method> handlers = new ArrayList<>();
		for (Method method : listenerClass.getDeclaredMethods()) {
			if (method.isAnnotationPresent(EventLink.class) && method.getParameterCount() == 1) {
				handlers.add(method);
			}
		}
		return Collections.unmodifiableList(handlers);
	}

	private static void invoke(Object listener, Method handler, Event event) {
		try {
			handler.invoke(listener, event);
		} catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e) {
			e.printStackTrace();
		}
	}
}
