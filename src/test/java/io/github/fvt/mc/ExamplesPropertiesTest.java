package io.github.fvt.mc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.fvt.model.Automaton;
import io.github.fvt.model.Examples;
import org.junit.jupiter.api.Test;

class ExamplesPropertiesTest {

    private static boolean check(Automaton a, String formula) {
        return new CtlModelChecker(a).holds(CtlParser.parse(formula));
    }

    @Test
    void trafficLightProperties() {
        Automaton a = Examples.traffic();
        assertTrue(a.deadlocks().isEmpty());
        assertTrue(check(a, "AG (red -> AX green)"));
        assertTrue(check(a, "AG AF green"));
        assertTrue(check(a, "EF yellow"));
        assertTrue(check(a, "AG !(red & green)"));
        assertTrue(check(a, "A[ !yellow U green ]"));
        assertFalse(check(a, "EG red"));
        assertFalse(check(a, "E[ red U yellow ]"));
        assertFalse(check(a, "AX yellow"));
    }

    @Test
    void mutexProperties() {
        Automaton a = Examples.mutex();
        assertTrue(a.deadlocks().isEmpty());
        assertEquals(8, a.states().size());
        // safety
        assertTrue(check(a, "AG !(c1 & c2)"));
        // reachability
        assertTrue(check(a, "EF c1"));
        assertTrue(check(a, "EF c2"));
        // the system can always return to the idle state
        assertTrue(check(a, "AG EF (n1 & n2)"));
        // liveness fails: process 2 can starve process 1
        assertFalse(check(a, "AG (t1 -> AF c1)"));
        // ... but there is always a fair-looking path where it succeeds
        assertTrue(check(a, "AG (t1 -> EF c1)"));
    }

    @Test
    void examplesLookup() {
        assertEquals(2, Examples.names().size());
        assertThrows(IllegalArgumentException.class, () -> Examples.byName("nope"));
    }
}