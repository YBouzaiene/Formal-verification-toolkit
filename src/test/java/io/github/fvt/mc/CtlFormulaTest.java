package io.github.fvt.mc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class CtlFormulaTest {
    private final CtlFormula p = CtlFormula.atom("p");
    private final CtlFormula q = CtlFormula.atom("q");

    @Test
    void derivedOperatorsExpandToTheSixCoreCases() {
        assertEquals(CtlFormula.eu(CtlFormula.TRUE, p), CtlFormula.ef(p));
        assertEquals(CtlFormula.au(CtlFormula.TRUE, p), CtlFormula.af(p));
        assertEquals(CtlFormula.not(CtlFormula.ex(CtlFormula.not(p))), CtlFormula.ax(p));
        assertEquals(CtlFormula.not(CtlFormula.af(CtlFormula.not(p))), CtlFormula.eg(p));
        assertEquals(CtlFormula.not(CtlFormula.ef(CtlFormula.not(p))), CtlFormula.ag(p));
        assertEquals(CtlFormula.not(CtlFormula.and(CtlFormula.not(p), CtlFormula.not(q))), CtlFormula.or(p, q));
        assertEquals(CtlFormula.or(CtlFormula.not(p), q), CtlFormula.implies(p, q));
    }

    @Test
    void toStringIsReadable() {
        assertEquals("true", CtlFormula.TRUE.toString());
        assertEquals("p", p.toString());
        assertEquals("!p", CtlFormula.not(p).toString());
        assertEquals("(p & q)", CtlFormula.and(p, q).toString());
        assertEquals("EX p", CtlFormula.ex(p).toString());
        assertEquals("E[p U q]", CtlFormula.eu(p, q).toString());
        assertEquals("A[p U q]", CtlFormula.au(p, q).toString());
    }

    @Test
    void rejectsInvalidArguments() {
        assertThrows(NullPointerException.class, () -> CtlFormula.atom(null));
        assertThrows(IllegalArgumentException.class, () -> CtlFormula.atom(" "));
        assertThrows(NullPointerException.class, () -> CtlFormula.not(null));
        assertThrows(NullPointerException.class, () -> CtlFormula.and(p, null));
        assertThrows(NullPointerException.class, () -> CtlFormula.and(null, p));
        assertThrows(NullPointerException.class, () -> CtlFormula.ex(null));
        assertThrows(NullPointerException.class, () -> CtlFormula.eu(null, p));
        assertThrows(NullPointerException.class, () -> CtlFormula.eu(p, null));
        assertThrows(NullPointerException.class, () -> CtlFormula.au(null, p));
        assertThrows(NullPointerException.class, () -> CtlFormula.au(p, null));
    }
}