package common.entity;

import java.io.Serializable;

/**
 * Anything that can be reserved for a task (class diagram, common.entity).
 * The prototype implements only {@code resourceId} and {@code version}; {@code latitude} / {@code longitude}
 * belong to the full design (the code is a subset of the model, ADR-0001).
 */
public abstract class Resource implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int resourceId;
    /** Optimistic-locking counter; raised by 1 on every successful update. */
    private final int version;

    protected Resource(int resourceId, int version) {
        this.resourceId = resourceId;
        this.version = version;
    }

    public int getResourceId() {
        return resourceId;
    }

    public int getVersion() {
        return version;
    }

    public abstract boolean isAvailable();

    public abstract int getOperatingHours();
}
