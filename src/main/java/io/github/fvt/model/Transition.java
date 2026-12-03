package io.github.fvt.model;

import java.util.Objects;

/** A labelled transition (q, e, q') of the automaton. */
public record Transition(String source, String label, String target) {
    public Transition {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(target, "target");
    }
}