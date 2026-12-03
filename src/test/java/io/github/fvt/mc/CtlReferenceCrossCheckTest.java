package io.github.fvt.mc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.fvt.model.Automaton;
import io.github.fvt.model.Transition;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Differential testing: the marking algorithm is compared with a naive, obviously correct
 * fixed-point computation on 400 random automata (deadlocks, self loops, parallel edges included).
 */
class CtlReferenceCrossCheckTest {
    private static final CtlFormula P = CtlFormula.atom("p");
    private static final CtlFormula Q = CtlFormula.atom("q");

    @Test
    void markingAgreesWithNaiveFixedPoints() {
        Random rnd = new Random(20260101L);
        for (int round = 0; round < 400; round++) {
            Automaton a = randomAutomaton(rnd);
            CtlModelChecker mc = new CtlModelChecker(a);
            Set<String> p = mc.mark(P);
            Set<String> q = mc.mark(Q);
            Set<String> all = new HashSet<>(a.states());
            String msg = "round " + round;

            assertEquals(refEx(a, q), mc.mark(CtlFormula.ex(Q)), "EX q, " + msg);
            assertEquals(refEu(a, p, q), mc.mark(CtlFormula.eu(P, Q)), "E[p U q], " + msg);
            assertEquals(refAu(a, p, q), mc.mark(CtlFormula.au(P, Q)), "A[p U q], " + msg);
            assertEquals(refEu(a, all, q), mc.mark(CtlFormula.ef(Q)), "EF q, " + msg);
            assertEquals(refAu(a, all, q), mc.mark(CtlFormula.af(Q)), "AF q, " + msg);
            assertEquals(refAg(a, p), mc.mark(CtlFormula.ag(P)), "AG p, " + msg);
        }
    }

    private static Automaton randomAutomaton(Random rnd) {
        int n = 2 + rnd.nextInt(6);
        Automaton a = new Automaton();
        for (int i = 0; i < n; i++) {
            a.addState("s" + i);
        }
        for (int i = 0; i < n; i++) {
            if (rnd.nextBoolean()) {
                a.label("s" + i, "p");
            }
            if (rnd.nextInt(10) < 4) {
                a.label("s" + i, "q");
            }
            int k = rnd.nextInt(4);
            for (int j = 0; j < k; j++) {
                a.addTransition("s" + i, "e", "s" + rnd.nextInt(n));
            }
        }
        return a.setInitial("s0");
    }

    private static boolean anySucc(Automaton a, String s, Set<String> z) {
        for (Transition t : a.outgoing(s)) {
            if (z.contains(t.target())) {
                return true;
            }
        }
        return false;
    }

    private static boolean allSucc(Automaton a, String s, Set<String> z) {
        for (Transition t : a.outgoing(s)) {
            if (!z.contains(t.target())) {
                return false;
            }
        }
        return true;
    }

    private static Set<String> refEx(Automaton a, Set<String> psi) {
        Set<String> r = new HashSet<>();
        for (String s : a.states()) {
            if (anySucc(a, s, psi)) {
                r.add(s);
            }
        }
        return r;
    }

    private static Set<String> refEu(Automaton a, Set<String> l, Set<String> r) {
        Set<String> z = new HashSet<>();
        while (true) {
            Set<String> next = new HashSet<>(r);
            for (String s : a.states()) {
                if (l.contains(s) && anySucc(a, s, z)) {
                    next.add(s);
                }
            }
            if (next.equals(z)) {
                return z;
            }
            z = next;
        }
    }

    private static Set<String> refAu(Automaton a, Set<String> l, Set<String> r) {
        Set<String> z = new HashSet<>();
        while (true) {
            Set<String> next = new HashSet<>(r);
            for (String s : a.states()) {
                if (l.contains(s) && a.degree(s) > 0 && allSucc(a, s, z)) {
                    next.add(s);
                }
            }
            if (next.equals(z)) {
                return z;
            }
            z = next;
        }
    }

    /** Greatest fixed point Z = p and AX Z (vacuous at deadlocks). */
    private static Set<String> refAg(Automaton a, Set<String> p) {
        Set<String> z = new HashSet<>(a.states());
        while (true) {
            Set<String> next = new HashSet<>();
            for (String s : a.states()) {
                if (p.contains(s) && allSucc(a, s, z)) {
                    next.add(s);
                }
            }
            if (next.equals(z)) {
                return z;
            }
            z = next;
        }
    }
}