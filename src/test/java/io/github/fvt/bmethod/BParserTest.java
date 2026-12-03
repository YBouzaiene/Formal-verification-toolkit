package io.github.fvt.bmethod;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BParserTest {
    private static final String COUNTER = """
            MACHINE C
            VARIABLES n
            INVARIANT n : 0..3
            INITIALISATION n := 0
            OPERATIONS
              inc = SELECT n < 3 THEN n := n + 1 END;
              idle = skip
            END
            """;

    @Test
    void parsesMachineStructure() {
        BMachine m = BParser.parse(COUNTER);
        assertEquals("C", m.name());
        assertEquals(List.of("n"), m.variables());
        assertEquals(2, m.operations().size());
        assertEquals("inc", m.operations().get(0).name());
        assertEquals("idle", m.operations().get(1).name());
        assertEquals(Map.of("n", 0), m.initialState());
    }

    @Test
    void parsesSets() {
        BMachine m = BParser.parse("""
                MACHINE T
                SETS A = {x, y}; B = {z}
                VARIABLES v
                INVARIANT v : A
                INITIALISATION v := x
                END
                """);
        assertEquals(List.of("x", "y"), m.sets().get("A"));
        assertEquals(List.of("z"), m.sets().get("B"));
        assertTrue(m.operations().isEmpty());
    }

    @Test
    void invariantIsEvaluated() {
        BMachine m = BParser.parse(COUNTER);
        assertTrue(m.invariant().eval(Map.of("n", 3)));
        assertTrue(m.invariant().eval(Map.of("n", 0)));
        assertFalse(m.invariant().eval(Map.of("n", 4)));
        assertFalse(m.invariant().eval(Map.of("n", -1)));
    }

    @Test
    void logicalOperatorsAndPrecedence() {
        BMachine m = BParser.parse("""
                MACHINE L
                VARIABLES a, b
                INVARIANT (a < b or a = 5) & not(b = 0) => a /= 9
                INITIALISATION a := 1 || b := 2
                END
                """);
        assertTrue(m.invariant().eval(Map.of("a", 1, "b", 2)));
        assertFalse(m.invariant().eval(Map.of("a", 9, "b", 10)));
        assertTrue(m.invariant().eval(Map.of("a", 9, "b", 0)));
    }

    @Test
    void parenthesisedExpressionsInComparisons() {
        BMachine m = BParser.parse("""
                MACHINE P
                VARIABLES n
                INVARIANT (n + 1) < 4 & (n) >= 0
                INITIALISATION n := 0
                END
                """);
        assertTrue(m.invariant().eval(Map.of("n", 2)));
        assertFalse(m.invariant().eval(Map.of("n", 3)));
    }

    @Test
    void commentsAreIgnored() {
        BMachine m = BParser.parse("MACHINE C /* a comment */ VARIABLES n INVARIANT n : 0..1 INITIALISATION n := 0 END");
        assertEquals("C", m.name());
    }

    @Test
    void uninitialisedVariableIsDetected() {
        BMachine m = BParser.parse("MACHINE U VARIABLES x, y INVARIANT x : 0..1 INITIALISATION x := 0 END");
        assertThrows(IllegalStateException.class, m::initialState);
    }

    @Test
    void rejectsMalformedMachines() {
        List<String> bad = List.of(
                "",
                "MACHINE",
                "MACHINE M VARIABLES x INVARIANT x : 0..1 INITIALISATION x := 0",
                "MACHINE M VARIABLES x INVARIANT x : 0..1 INITIALISATION y := 0 END",
                "MACHINE M VARIABLES x INVARIANT x : 0..1 INITIALISATION x := 0 || x := 1 END",
                "MACHINE M VARIABLES x INVARIANT x : 0..1 INITIALISATION x := zzz END",
                "MACHINE M VARIABLES x INVARIANT x INITIALISATION x := 0 END",
                "MACHINE M VARIABLES x INVARIANT x : 0..1 INITIALISATION x := 0 END END",
                "MACHINE M VARIABLES x, x INVARIANT x : 0..1 INITIALISATION x := 0 END",
                "MACHINE M SETS S = {a, a} VARIABLES x INVARIANT x : S INITIALISATION x := a END",
                "MACHINE M VARIABLES x INVARIANT x : 0..1 INITIALISATION x := 0 OPERATIONS o = skip; o = skip END",
                "MACHINE M VARIABLES x INVARIANT x : 0..1 INITIALISATION x := 0 /* END",
                "MACHINE M VARIABLES x INVARIANT x : 0..1 INITIALISATION x := # END");
        for (String text : bad) {
            assertThrows(IllegalArgumentException.class, () -> BParser.parse(text), "input: " + text);
        }
        assertThrows(IllegalArgumentException.class, () -> BParser.parse(null));
    }

    @Test
    void typeErrorsAreReportedAtEvaluationTime() {
        BMachine m = BParser.parse("""
                MACHINE T
                SETS S = {a}
                VARIABLES v
                INVARIANT v < 3
                INITIALISATION v := a
                END
                """);
        assertThrows(IllegalArgumentException.class, () -> m.invariant().eval(Map.of("v", "a")));
    }
}