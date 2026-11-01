package pk.mediflow.persistence;

import java.util.function.Supplier;

/** One business mutation, including all repository changes, commits or rolls back together. */
public interface WorkUnit {
    <T> T write(Supplier<T> action);
}
