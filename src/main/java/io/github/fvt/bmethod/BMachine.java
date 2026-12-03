package io.github.fvt.bmethod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** A machine of the supported B subset: enumerated sets, variables, invariant, initialisation, operations. */
public final class BMachine {

    /** Expression over a state (variable name to value; values are Integer or String). */
    @FunctionalInterface
    public interface Expr {
        Object eval(Map<String, Object> state);
    }

    /** Predicate over a state. */
    @FunctionalInterface
    public interface Pred {
        boolean eval(Map<String, Object> state);
    }

    /** One guarded branch of an operation: SELECT guard THEN assignments. */
    public record Branch(Pred guard, Map<String, Expr> assignments) {
    }

    public record Operation(String name, List<Branch> branches) {
    }

    private final String name;
    private final Map<String, List<String>> sets;
    private final List<String> variables;
    private final Pred invariant;
    private final Map<String, Expr> init;
    private final List<Operation> operations;

    public BMachine(String name, Map<String, List<String>> sets, List<String> variables, Pred invariant,
                    Map<String, Expr> init, List<Operation> operations) {
        this.name = Objects.requireNonNull(name);
        this.sets = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(sets)));
        this.variables = List.copyOf(Objects.requireNonNull(variables));
        this.invariant = Objects.requireNonNull(invariant);
        this.init = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(init)));
        this.operations = List.copyOf(Objects.requireNonNull(operations));
    }

    public String name() {
        return name;
    }

    public Map<String, List<String>> sets() {
        return sets;
    }

    public List<String> variables() {
        return variables;
    }

    public Pred invariant() {
        return invariant;
    }

    public List<Operation> operations() {
        return operations;
    }

    /** The initial state; every variable must be initialised. */
    public Map<String, Object> initialState() {
        Map<String, Object> raw = apply(new LinkedHashMap<>(), init);
        for (String v : variables) {
            if (!raw.containsKey(v)) {
                throw new IllegalStateException("variable " + v + " is not initialised");
            }
        }
        return ordered(raw);
    }

    /** Parallel assignment: all right-hand sides are evaluated in the old state. */
    public static Map<String, Object> apply(Map<String, Object> state, Map<String, Expr> assignments) {
        Map<String, Object> next = new LinkedHashMap<>(state);
        for (Map.Entry<String, Expr> e : assignments.entrySet()) {
            next.put(e.getKey(), e.getValue().eval(state));
        }
        return next;
    }

    /** Copy of the state with keys in declaration order. */
    public Map<String, Object> ordered(Map<String, Object> state) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (String v : variables) {
            result.put(v, state.get(v));
        }
        return result;
    }

    List<String> mutableVariables() {
        return new ArrayList<>(variables);
    }
}