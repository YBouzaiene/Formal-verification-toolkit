package io.github.fvt.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Labelled transition system A = (Q, E, T, q0, l) as in the course (R. Drira, ENSI).
 * Q: states, E: transition labels, T: transitions, q0: initial state,
 * l: states -> sets of atomic propositions.
 */
public final class Automaton {
    private final Set<String> states = new LinkedHashSet<>();
    private final List<Transition> transitions = new ArrayList<>();
    private final Map<String, Set<String>> labels = new HashMap<>();
    private final Map<String, List<Transition>> outgoing = new HashMap<>();
    private final Map<String, List<Transition>> incoming = new HashMap<>();
    private String initial;

    public Automaton addState(String state) {
        Objects.requireNonNull(state, "state");
        if (state.isBlank()) {
            throw new IllegalArgumentException("state name must not be blank");
        }
        if (states.add(state)) {
            labels.put(state, new TreeSet<>());
            outgoing.put(state, new ArrayList<>());
            incoming.put(state, new ArrayList<>());
        }
        return this;
    }

    public Automaton addTransition(String from, String event, String to) {
        requireState(from);
        requireState(to);
        Transition t = new Transition(from, event, to);
        transitions.add(t);
        outgoing.get(from).add(t);
        incoming.get(to).add(t);
        return this;
    }

    public Automaton setInitial(String state) {
        requireState(state);
        this.initial = state;
        return this;
    }

    public Automaton label(String state, String... props) {
        requireState(state);
        labels.get(state).addAll(Arrays.asList(props));
        return this;
    }

    public Set<String> states() {
        return Collections.unmodifiableSet(states);
    }

    public List<Transition> transitions() {
        return Collections.unmodifiableList(transitions);
    }

    public String initial() {
        if (initial == null) {
            throw new IllegalStateException("no initial state defined");
        }
        return initial;
    }

    public Set<String> propositions(String state) {
        requireState(state);
        return Collections.unmodifiableSet(labels.get(state));
    }

    public List<Transition> outgoing(String state) {
        requireState(state);
        return Collections.unmodifiableList(outgoing.get(state));
    }

    public List<Transition> incoming(String state) {
        requireState(state);
        return Collections.unmodifiableList(incoming.get(state));
    }

    /** Number of transitions whose source is the given state. */
    public int degree(String state) {
        return outgoing(state).size();
    }

    /** States without any outgoing transition. */
    public Set<String> deadlocks() {
        Set<String> result = new LinkedHashSet<>();
        for (String s : states) {
            if (outgoing.get(s).isEmpty()) {
                result.add(s);
            }
        }
        return result;
    }

    private void requireState(String state) {
        if (state == null || !states.contains(state)) {
            throw new IllegalArgumentException("unknown state: " + state);
        }
    }
}