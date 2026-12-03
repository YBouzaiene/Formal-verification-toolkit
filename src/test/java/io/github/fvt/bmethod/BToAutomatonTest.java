package io.github.fvt.bmethod;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.fvt.mc.CtlModelChecker;
import io.github.fvt.mc.CtlParser;
import io.github.fvt.model.Automaton;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class BToAutomatonTest {

    private static Automaton fromFile(String file) throws IOException {
        return BToAutomaton.convert(BParser.parse(Files.readString(Path.of("b-method/specs/" + file))));
    }

    private static Automaton conv(String source) {
        return BToAutomaton.convert(BParser.parse(source), 1000);
    }

    private static boolean holds(Automaton a, String formula) {
        return new CtlModelChecker(a).holds(CtlParser.parse(formula));
    }

    @Test
    void mutexMachineBecomesAnAutomaton() throws IOException {
        Automaton a = fromFile("MutexSimple.mch");
        assertEquals(8, a.states().size());
        assertEquals(14, a.transitions().size());
        assertTrue(a.deadlocks().isEmpty());
        assertEquals("p1=idle,p2=idle", a.initial());
        assertTrue(a.propositions("p1=idle,p2=idle").contains("p1_idle"));
        assertTrue(holds(a, "AG !inv_violated"));
        assertTrue(holds(a, "AG !(p1_critical & p2_critical)"));
        assertTrue(holds(a, "EF p1_critical"));
        assertTrue(holds(a, "AG EF (p1_idle & p2_idle)"));
        assertFalse(holds(a, "AG (p1_trying -> AF p1_critical)"));
    }

    @Test
    void trafficMachine() throws IOException {
        Automaton a = fromFile("TrafficSimple.mch");
        assertEquals(3, a.states().size());
        assertEquals(3, a.transitions().size());
        assertTrue(holds(a, "AG AF light_green"));
        assertTrue(holds(a, "AG (light_red -> AX light_green)"));
        assertFalse(holds(a, "EG light_red"));
    }

    @Test
    void counterMachine() throws IOException {
        Automaton a = fromFile("Counter.mch");
        assertEquals(4, a.states().size());
        assertTrue(a.deadlocks().isEmpty());
        assertTrue(holds(a, "EF n_3"));
        assertTrue(holds(a, "AG EF n_0"));
        assertTrue(holds(a, "AG !inv_violated"));
    }

    @Test
    void deadlocksAreLabelled() {
        Automaton a = conv("""
                MACHINE D
                VARIABLES n
                INVARIANT n : 0..3
                INITIALISATION n := 0
                OPERATIONS
                  inc = SELECT n < 3 THEN n := n + 1 END
                END
                """);
        assertEquals(1, a.deadlocks().size());
        assertTrue(a.propositions("n=3").contains("deadlock"));
        assertFalse(holds(a, "AG !deadlock"));
        assertTrue(holds(a, "AF deadlock"));
    }

    @Test
    void invariantViolationIsDetected() {
        Automaton a = conv("""
                MACHINE Bad
                SETS STATUS = {idle, trying, critical}
                VARIABLES p1, p2
                INVARIANT not(p1 = critical & p2 = critical)
                INITIALISATION p1 := idle || p2 := idle
                OPERATIONS
                  enter1 = SELECT p1 = idle THEN p1 := critical END;
                  enter2 = SELECT p2 = idle THEN p2 := critical END
                END
                """);
        assertTrue(holds(a, "EF inv_violated"));
        assertTrue(a.propositions("p1=critical,p2=critical").contains("inv_violated"));
    }

    @Test
    void typingInvariantViolationIsDetected() {
        Automaton a = conv("""
                MACHINE T
                VARIABLES n
                INVARIANT n : 0..2
                INITIALISATION n := 0
                OPERATIONS
                  inc = SELECT n < 3 THEN n := n + 1 END
                END
                """);
        assertEquals(4, a.states().size());
        assertTrue(holds(a, "EF inv_violated"));
        assertTrue(a.propositions("n=3").contains("inv_violated"));
        assertFalse(a.propositions("n=2").contains("inv_violated"));
    }

    @Test
    void nondeterministicChoiceCreatesSeveralTransitions() {
        Automaton a = conv("""
                MACHINE N
                VARIABLES x
                INVARIANT x : 0..2
                INITIALISATION x := 0
                OPERATIONS
                  choose = SELECT x = 0 THEN x := 1 WHEN x = 0 THEN x := 2 END
                END
                """);
        assertEquals(3, a.states().size());
        assertEquals(2, a.degree("x=0"));
        assertTrue(holds(a, "EX x_1"));
        assertTrue(holds(a, "EX x_2"));
        assertFalse(holds(a, "AX x_1"));
    }

    @Test
    void assignmentsAreParallel() {
        Automaton a = conv("""
                MACHINE S
                VARIABLES a, b
                INVARIANT a : 0..1 & b : 0..1
                INITIALISATION a := 0 || b := 1
                OPERATIONS
                  swap = SELECT a /= b THEN a := b || b := a END
                END
                """);
        assertEquals(2, a.states().size());
        assertTrue(a.states().contains("a=1,b=0"));
        assertFalse(a.states().contains("a=1,b=1"));
    }

    @Test
    void negativeNumbersGetSafePropositionNames() {
        Automaton a = conv("""
                MACHINE Neg
                VARIABLES n
                INVARIANT n : -1..1
                INITIALISATION n := -1
                OPERATIONS
                  up = SELECT n < 1 THEN n := n + 1 END
                END
                """);
        assertEquals(3, a.states().size());
        assertTrue(a.propositions("n=-1").contains("n_m1"));
        assertTrue(holds(a, "EF n_1"));
    }

    @Test
    void duplicateTransitionsAreMerged() {
        Automaton a = conv("""
                MACHINE Dup
                VARIABLES x
                INVARIANT x : 0..1
                INITIALISATION x := 0
                OPERATIONS
                  go = SELECT x = 0 THEN x := 1 WHEN x = 0 THEN x := 1 END
                END
                """);
        assertEquals(1, a.degree("x=0"));
    }

    @Test
    void stateLimitIsEnforced() {
        BMachine m = BParser.parse("""
                MACHINE Big
                VARIABLES n
                INVARIANT n : 0..1000
                INITIALISATION n := 0
                OPERATIONS
                  inc = SELECT n < 1000 THEN n := n + 1 END
                END
                """);
        assertThrows(IllegalStateException.class, () -> BToAutomaton.convert(m, 10));
        assertEquals(1001, BToAutomaton.convert(m).states().size());
        assertThrows(IllegalArgumentException.class, () -> BToAutomaton.convert(m, 0));
    }

    @Test
    void missingInitialisationFailsConversion() {
        BMachine m = BParser.parse("MACHINE U VARIABLES x, y INVARIANT x : 0..1 INITIALISATION x := 0 END");
        assertThrows(IllegalStateException.class, () -> BToAutomaton.convert(m));
    }
}