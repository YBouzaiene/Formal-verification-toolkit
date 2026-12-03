package io.github.fvt.bmethod;

import io.github.fvt.bmethod.BMachine.Branch;
import io.github.fvt.bmethod.BMachine.Operation;
import io.github.fvt.model.Automaton;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;

/**
 * Converts a B machine into an {@link Automaton} by exhaustive exploration of the reachable states.
 * States are named "var=value,var=value". Each state is labelled with "var_value" propositions
 * (negative numbers: "var_m1"), with "inv_violated" when the invariant does not hold, and with
 * "deadlock" when no operation is enabled. Transition labels are operation names.
 */
public final class BToAutomaton {
    private BToAutomaton() {
    }

    public static Automaton convert(BMachine machine) {
        return convert(machine, 100_000);
    }

    public static Automaton convert(BMachine machine, int maxStates) {
        if (maxStates < 1) {
            throw new IllegalArgumentException("maxStates must be positive");
        }
        Automaton automaton = new Automaton();
        Map<String, Map<String, Object>> states = new LinkedHashMap<>();
        Deque<String> todo = new ArrayDeque<>();
        String initial = register(machine, automaton, states, todo, machine.initialState());
        automaton.setInitial(initial);
        Set<String> seen = new HashSet<>();
        while (!todo.isEmpty()) {
            String source = todo.poll();
            Map<String, Object> state = states.get(source);
            for (Operation op : machine.operations()) {
                for (Branch branch : op.branches()) {
                    if (!branch.guard().eval(state)) {
                        continue;
                    }
                    Map<String, Object> next = machine.ordered(BMachine.apply(state, branch.assignments()));
                    String target = nameOf(machine, next);
                    if (!states.containsKey(target)) {
                        if (states.size() >= maxStates) {
                            throw new IllegalStateException("more than " + maxStates + " reachable states");
                        }
                        register(machine, automaton, states, todo, next);
                    }
                    if (seen.add(source + "\u0000" + op.name() + "\u0000" + target)) {
                        automaton.addTransition(source, op.name(), target);
                    }
                }
            }
            if (automaton.degree(source) == 0) {
                automaton.label(source, "deadlock");
            }
        }
        return automaton;
    }

    private static String register(BMachine machine, Automaton automaton,
                                   Map<String, Map<String, Object>> states, Deque<String> todo,
                                   Map<String, Object> state) {
        String name = nameOf(machine, state);
        states.put(name, state);
        automaton.addState(name);
        List<String> props = new ArrayList<>();
        for (Map.Entry<String, Object> e : state.entrySet()) {
            props.add(e.getKey() + "_" + sanitize(e.getValue()));
        }
        if (!machine.invariant().eval(state)) {
            props.add("inv_violated");
        }
        automaton.label(name, props.toArray(new String[0]));
        todo.add(name);
        return name;
    }

    static String nameOf(BMachine machine, Map<String, Object> state) {
        StringJoiner joiner = new StringJoiner(",");
        for (String v : machine.variables()) {
            joiner.add(v + "=" + state.get(v));
        }
        return joiner.toString();
    }

    private static String sanitize(Object value) {
        if (value instanceof Integer i && i < 0) {
            return "m" + (-(long) i);
        }
        return String.valueOf(value);
    }
}