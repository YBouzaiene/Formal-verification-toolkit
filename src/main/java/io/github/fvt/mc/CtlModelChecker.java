package io.github.fvt.mc;

import io.github.fvt.model.Automaton;
import io.github.fvt.model.Transition;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * CTL model checking by marking (R. Drira, ENSI-GLII, chapter 2).
 * mark(phi) returns the set of states marked with phi; A |= phi iff q0 is marked.
 * Results are memoised per sub-formula. The automaton must not be modified after the
 * checker has been created (create a new checker instead).
 */
public final class CtlModelChecker {
    private final Automaton automaton;
    private final Map<CtlFormula, Set<String>> marks = new HashMap<>();

    public CtlModelChecker(Automaton automaton) {
        this.automaton = Objects.requireNonNull(automaton);
    }

    public boolean holds(CtlFormula phi) {
        return mark(phi).contains(automaton.initial());
    }

    public Set<String> mark(CtlFormula phi) {
        Objects.requireNonNull(phi);
        Set<String> cached = marks.get(phi);
        if (cached != null) {
            return cached;
        }
        Set<String> result;
        if (phi instanceof CtlFormula.True) {
            result = new LinkedHashSet<>(automaton.states());
        } else if (phi instanceof CtlFormula.Atom atom) {
            result = markAtom(atom);
        } else if (phi instanceof CtlFormula.Not not) {
            result = markNot(not);
        } else if (phi instanceof CtlFormula.And and) {
            result = markAnd(and);
        } else if (phi instanceof CtlFormula.EX exF) {
            result = markEx(exF);
        } else if (phi instanceof CtlFormula.EU euF) {
            result = markEu(euF);
        } else {
            result = markAu((CtlFormula.AU) phi);
        }
        Set<String> frozen = Collections.unmodifiableSet(result);
        marks.put(phi, frozen);
        return frozen;
    }

    /** Case 1: atomic proposition. */
    private Set<String> markAtom(CtlFormula.Atom phi) {
        Set<String> result = new LinkedHashSet<>();
        for (String q : automaton.states()) {
            if (automaton.propositions(q).contains(phi.name())) {
                result.add(q);
            }
        }
        return result;
    }

    /** Case 2: negation. */
    private Set<String> markNot(CtlFormula.Not phi) {
        Set<String> psi = mark(phi.f());
        Set<String> result = new LinkedHashSet<>();
        for (String q : automaton.states()) {
            if (!psi.contains(q)) {
                result.add(q);
            }
        }
        return result;
    }

    /** Case 3: conjunction. */
    private Set<String> markAnd(CtlFormula.And phi) {
        Set<String> psi1 = mark(phi.left());
        Set<String> psi2 = mark(phi.right());
        Set<String> result = new LinkedHashSet<>();
        for (String q : automaton.states()) {
            if (psi1.contains(q) && psi2.contains(q)) {
                result.add(q);
            }
        }
        return result;
    }

    /** Case 4: EX psi. For each transition (q, e, q'), if q' is marked psi then mark q. */
    private Set<String> markEx(CtlFormula.EX phi) {
        Set<String> psi = mark(phi.f());
        Set<String> result = new LinkedHashSet<>();
        for (Transition t : automaton.transitions()) {
            if (psi.contains(t.target())) {
                result.add(t.source());
            }
        }
        return result;
    }

    /** Case 5: E[psi1 U psi2]. Backward search from psi2-states through predecessors satisfying psi1. */
    private Set<String> markEu(CtlFormula.EU phi) {
        Set<String> psi1 = mark(phi.left());
        Set<String> psi2 = mark(phi.right());
        Set<String> result = new LinkedHashSet<>();
        Set<String> seen = new HashSet<>(psi2);
        Deque<String> todo = new ArrayDeque<>(psi2);
        while (!todo.isEmpty()) {
            String q = todo.poll();
            result.add(q);
            for (Transition t : automaton.incoming(q)) {
                String pred = t.source();
                if (!seen.contains(pred) && psi1.contains(pred)) {
                    seen.add(pred);
                    todo.add(pred);
                }
            }
        }
        return result;
    }

    /**
     * Case 6: A[psi1 U psi2]. Each state gets a counter nb = degree(q); when a successor is
     * marked the counter of its predecessor decreases; at 0 (and psi1) the predecessor is marked.
     * The set "queued" avoids processing a psi2-state twice (a flaw of the literal slide pseudo-code).
     * A state with no successor that does not satisfy psi2 is never marked.
     */
    private Set<String> markAu(CtlFormula.AU phi) {
        Set<String> psi1 = mark(phi.left());
        Set<String> psi2 = mark(phi.right());
        Map<String, Integer> nb = new HashMap<>();
        for (String q : automaton.states()) {
            nb.put(q, automaton.degree(q));
        }
        Set<String> result = new LinkedHashSet<>();
        Set<String> queued = new HashSet<>(psi2);
        Deque<String> todo = new ArrayDeque<>(psi2);
        while (!todo.isEmpty()) {
            String q = todo.poll();
            result.add(q);
            for (Transition t : automaton.incoming(q)) {
                String pred = t.source();
                int remaining = nb.merge(pred, -1, Integer::sum);
                if (remaining == 0 && psi1.contains(pred) && queued.add(pred)) {
                    todo.add(pred);
                }
            }
        }
        return result;
    }
}