package com.example.di.container;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A toy dependency-injection container in about 100 lines.
 * It knows a list of @Component classes, creates each one at most once (a singleton),
 * and fills every constructor parameter by looking up (or creating) a matching component.
 */
public class ToyContainer {

    private final List<Class<?>> components = new ArrayList<>();
    private final Map<Class<?>, Object> singletons = new HashMap<>();
    private final List<Class<?>> inCreation = new ArrayList<>();   // detects cycles

    public ToyContainer(Class<?>... candidates) {
        for (Class<?> c : candidates) {
            if (c.isAnnotationPresent(Component.class)) {
                components.add(c);
                log("registered " + c.getSimpleName());
            } else {
                log("skipped    " + c.getSimpleName() + " (no @Component)");
            }
        }
    }

    /** Returns the one component that is a {@code type}: creating it, and its dependencies, if needed. */
    public <T> T getBean(Class<T> type) {
        Class<?> impl = findImplementation(type);
        Object existing = singletons.get(impl);
        if (existing != null) {
            log("reuse      " + impl.getSimpleName());
            return type.cast(existing);
        }
        if (inCreation.contains(impl)) {
            throw new IllegalStateException("dependency cycle: " + path(impl));
        }
        inCreation.add(impl);
        try {
            Object created = create(impl);
            singletons.put(impl, created);
            return type.cast(created);
        } finally {
            inCreation.remove(impl);
        }
    }

    /** Finds the single registered class that can be assigned to {@code type}. */
    private Class<?> findImplementation(Class<?> type) {
        List<Class<?>> matches = new ArrayList<>();
        for (Class<?> c : components) {
            if (type.isAssignableFrom(c)) {        // c is type, implements it, or extends it
                matches.add(c);
            }
        }
        if (matches.isEmpty()) {
            throw new IllegalStateException("no @Component found for " + type.getSimpleName());
        }
        if (matches.size() > 1) {
            throw new IllegalStateException(type.getSimpleName() + " is ambiguous: "
                    + matches.stream().map(Class::getSimpleName).toList());
        }
        return matches.get(0);
    }

    /** Calls the class's only public constructor, after resolving each parameter. */
    private Object create(Class<?> impl) {
        Constructor<?>[] constructors = impl.getConstructors();
        if (constructors.length != 1) {
            throw new IllegalStateException(impl.getSimpleName()
                    + " needs exactly one public constructor, found " + constructors.length);
        }
        Constructor<?> constructor = constructors[0];
        Class<?>[] parameterTypes = constructor.getParameterTypes();
        log("create     " + impl.getSimpleName() + ", needs "
                + Arrays.stream(parameterTypes).map(Class::getSimpleName).toList());

        Object[] arguments = new Object[parameterTypes.length];
        for (int i = 0; i < parameterTypes.length; i++) {
            arguments[i] = getBean(parameterTypes[i]);       // recursion: dependencies first
        }
        try {
            Object instance = constructor.newInstance(arguments);
            log("created    " + impl.getSimpleName());
            return instance;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("could not create " + impl.getSimpleName(), e);
        }
    }

    private String path(Class<?> again) {
        List<String> names = new ArrayList<>(inCreation.stream().map(Class::getSimpleName).toList());
        names.add(again.getSimpleName());
        return String.join(" -> ", names);
    }

    private void log(String message) {
        System.out.println("[container] " + "  ".repeat(inCreation.size()) + message);
    }
}
