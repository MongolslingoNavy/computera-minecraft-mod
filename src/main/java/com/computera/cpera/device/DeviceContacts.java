package com.computera.cpera.device;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/** One discovery pass for one capability. A failed face cannot hide another contact. */
public final class DeviceContacts {
    private final Set<Object> handlers = Collections.newSetFromMap(new IdentityHashMap<>());

    /** Visit each distinct handler, trying the unsided view only if every wired face missed. */
    public <D> boolean visit(Iterable<D> sides, Function<D, ?> probe, boolean shared, Consumer<D> emit) {
        boolean found = false;
        for (D side : sides) {
            Object handler = probe.apply(side);
            if (handler == null) continue;
            found = true;
            if (handlers.add(handler)) emit.accept(side);
            if (shared) break;
        }
        if (found) return true;
        Object unsided = probe.apply(null);
        if (unsided == null) return false;
        if (handlers.add(unsided)) emit.accept(null);
        return true;
    }
}
