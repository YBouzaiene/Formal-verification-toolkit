package io.github.fvt.mc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.fvt.model.Automaton;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** One test group per case of the marking procedure (cases 1-6 of the course) plus derived operators. */
class CtlModelCheckerTest {
    private static final CtlFormula P = CtlFormula.atom("p");
    private static final CtlFormula Q = CtlFormula.atom("q");

    /** s0{p} -> s1{p} -> s2{q} -> s2 */
    private static Automaton chain() {
        return new Automaton().addState("s0").addState("s1").addState("s2")
                .label("s0", "p").label("s1", "p").label("s2", "q")
                .addTransition("s0", "a", "s1").addTransition("s1", "a", "s2").addTransition("s2", "a", "s2")
                .setInitial("s0");
    }

    /** b0{p} -> b1{q}, b0 -> b2{}, b1 -> b1, b2 -> b2 */
    private static Automaton branching() {
        return new Automaton().addState("b0").addState("b1").addState("b2")
                .label("b0", "p").label("b1", "q")
                .addTransition("b0", "a", "b1").addTransition("b0", "a", "b2")
                .addTransition("b1", "a", "b1").addTransition("b2", "a", "b2")
                .setInitial("b0");
    }

    private static Set<String> mark(Automaton a, CtlFormula f) {
        return new CtlModelChecker(a).mark(f);
    }

    // ---- case 1 ----
    @Test
    void case1AtomicProposition() {
        assertEquals(Set.of("s0", "s1"), mark(chain(), P));
        assertEquals(Set.of("s2"), mark(chain(), Q));
        assertEquals(Set.of(), mark(chain(), CtlFormula.atom("unknown")));
        assertEquals(Set.of("s0", "s1", "s2"), mark(chain(), CtlFormula.TRUE));
    }

    // ---- case 2 ----
    @Test
    void case2Negation() {
        assertEquals(Set.of("s2"), mark(chain(), CtlFormula.not(P)));
        assertEquals(Set.of("s0", "s1", "s2"), mark(chain(), CtlFormula.not(CtlFormula.atom("zzz"))));
    }

    // ---- case 3 ----
    @Test
    void case3Conjunction() {
        assertEquals(Set.of(), mark(chain(), CtlFormula.and(P, Q)));
        assertEquals(Set.of("s0", "s1"), mark(chain(), CtlFormula.and(P, CtlFormula.not(Q))));
        assertEquals(Set.of("s0", "s1", "s2"), mark(chain(), CtlFormula.or(P, Q)));
    }

    // ---- case 4 ----
    @Test
    void case4ExistsNext() {
        assertEquals(Set.of("s0"), mark(chain(), CtlFormula.ex(P)));
        assertEquals(Set.of("s1", "s2"), mark(chain(), CtlFormula.ex(Q)));
        assertEquals(Set.of("b0", "b1"), mark(branching(), CtlFormula.ex(Q)));
    }

    // ---- case 5 ----
    @Test
    void case5ExistsUntil() {
        assertEquals(Set.of("s0", "s1", "s2"), mark(chain(), CtlFormula.eu(P, Q)));
        assertEquals(Set.of("b0", "b1"), mark(branching(), CtlFormula.eu(P, Q)));
        assertEquals(Set.of("b1"), mark(branching(), CtlFormula.eu(CtlFormula.not(P), Q)));
        assertEquals(Set.of(), mark(chain(), CtlFormula.eu(P, CtlFormula.atom("zzz"))));
    }

    // ---- case 6 ----
    @Test
    void case6AllUntil() {
        assertEquals(Set.of("s0", "s1", "s2"), mark(chain(), CtlFormula.au(P, Q)));
        assertEquals(Set.of("b1"), mark(branching(), CtlFormula.au(P, Q)));
        assertEquals(Set.of(), mark(chain(), CtlFormula.au(P, CtlFormula.atom("zzz"))));
    }

    @Test
    void case6DoesNotProcessAnAlreadyQueuedStateTwice() {
        // Regression for the literal slide pseudo-code: s1 satisfies q and is queued initially;
        // a second processing would wrongly bring the counter of s3 to zero.
        Automaton a = new Automaton().addState("s1").addState("s2").addState("s3").addState("s4")
                .label("s1", "p", "q").label("s2", "q").label("s3", "p")
                .addTransition("s1", "a", "s2").addTransition("s2", "a", "s2")
                .addTransition("s3", "a", "s1").addTransition("s3", "a", "s4")
                .addTransition("s4", "a", "s4").setInitial("s3");
        CtlModelChecker mc = new CtlModelChecker(a);
        assertEquals(Set.of("s1", "s2"), mc.mark(CtlFormula.au(P, Q)));
        assertFalse(mc.holds(CtlFormula.au(P, Q)));
    }

    @Test
    void case6HandlesParallelTransitions() {
        Automaton a = new Automaton().addState("x").addState("y")
                .label("y", "q").label("x", "p")
                .addTransition("x", "a", "y").addTransition("x", "b", "y").addTransition("y", "a", "y")
                .setInitial("x");
        assertEquals(Set.of("x", "y"), mark(a, CtlFormula.au(P, Q)));
    }

    // ---- deadlocks ----
    @Test
    void deadlockStatesFollowTheFiniteSemantics() {
        Automaton a = new Automaton().addState("d0").addState("d1")
                .label("d0", "p").addTransition("d0", "a", "d1").setInitial("d0");
        assertEquals(Set.of("d0"), mark(a, CtlFormula.ex(CtlFormula.TRUE)));
        assertEquals(Set.of(), mark(a, CtlFormula.au(P, Q)));
        assertEquals(Set.of("d0"), mark(a, CtlFormula.af(P)));
        // vacuous truth of AX in a deadlock state
        assertEquals(Set.of("d1"), mark(a, CtlFormula.ax(P)));
    }

    // ---- derived operators ----
    @Test
    void derivedOperators() {
        Automaton b = branching();
        assertEquals(Set.of("b0", "b1"), mark(b, CtlFormula.ef(Q)));
        assertEquals(Set.of("b1"), mark(b, CtlFormula.af(Q)));
        assertEquals(Set.of("b1"), mark(b, CtlFormula.ax(Q)));
        assertEquals(Set.of("b0", "b2"), mark(b, CtlFormula.eg(CtlFormula.not(Q))));
        assertEquals(Set.of(), mark(b, CtlFormula.ag(P)));
        assertEquals(Set.of("b0", "b1", "b2"), mark(b, CtlFormula.ag(CtlFormula.TRUE)));
        assertEquals(Set.of("b1"), mark(b, CtlFormula.ag(Q)));
    }

    @Test
    void dualities() {
        Automaton a = branching();
        CtlModelChecker mc = new CtlModelChecker(a);
        assertEquals(mc.mark(CtlFormula.ag(P)), mc.mark(CtlFormula.not(CtlFormula.ef(CtlFormula.not(P)))));
        assertEquals(mc.mark(CtlFormula.ax(Q)), mc.mark(CtlFormula.not(CtlFormula.ex(CtlFormula.not(Q)))));
    }

    // ---- API ----
    @Test
    void holdsUsesTheInitialState() {
        assertTrue(new CtlModelChecker(chain()).holds(P));
        assertFalse(new CtlModelChecker(chain()).holds(Q));
    }

    @Test
    void marksAreMemoised() {
        CtlModelChecker mc = new CtlModelChecker(chain());
        assertSame(mc.mark(CtlFormula.ef(Q)), mc.mark(CtlFormula.ef(Q)));
    }

    @Test
    void resultIsUnmodifiable() {
        Set<String> r = mark(chain(), P);
        assertThrows(UnsupportedOperationException.class, () -> r.add("x"));
    }

    @Test
    void rejectsNulls() {
        assertThrows(NullPointerException.class, () -> new CtlModelChecker(null));
        assertThrows(NullPointerException.class, () -> new CtlModelChecker(chain()).mark(null));
    }

    @Test
    void holdsRequiresAnInitialState() {
        Automaton a = new Automaton().addState("a");
        assertThrows(IllegalStateException.class, () -> new CtlModelChecker(a).holds(CtlFormula.TRUE));
    }
}