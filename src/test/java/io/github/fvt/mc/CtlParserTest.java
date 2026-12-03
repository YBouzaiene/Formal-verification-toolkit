package io.github.fvt.mc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

class CtlParserTest {
    private final CtlFormula p = CtlFormula.atom("p");
    private final CtlFormula q = CtlFormula.atom("q");
    private final CtlFormula r = CtlFormula.atom("r");

    @Test
    void parsesAtomsAndConstants() {
        assertEquals(p, CtlParser.parse("p"));
        assertEquals(p, CtlParser.parse("  p  "));
        assertEquals(CtlFormula.atom("c1_x"), CtlParser.parse("c1_x"));
        assertEquals(CtlFormula.TRUE, CtlParser.parse("true"));
    }

    @Test
    void respectsPrecedenceAndAssociativity() {
        assertEquals(CtlFormula.or(CtlFormula.and(p, q), r), CtlParser.parse("p & q | r"));
        assertEquals(CtlFormula.or(p, CtlFormula.and(q, r)), CtlParser.parse("p | q & r"));
        assertEquals(CtlFormula.implies(p, CtlFormula.implies(q, r)), CtlParser.parse("p -> q -> r"));
        assertEquals(CtlFormula.and(CtlFormula.or(p, q), r), CtlParser.parse("(p | q) & r"));
        assertEquals(CtlFormula.not(CtlFormula.and(p, q)), CtlParser.parse("!(p & q)"));
    }

    @Test
    void parsesTemporalOperators() {
        assertEquals(CtlFormula.ex(p), CtlParser.parse("EX p"));
        assertEquals(CtlFormula.ax(p), CtlParser.parse("AX p"));
        assertEquals(CtlFormula.ef(p), CtlParser.parse("EF p"));
        assertEquals(CtlFormula.af(p), CtlParser.parse("AF p"));
        assertEquals(CtlFormula.eg(p), CtlParser.parse("EG p"));
        assertEquals(CtlFormula.ag(p), CtlParser.parse("AG p"));
        assertEquals(CtlFormula.eu(p, q), CtlParser.parse("E[p U q]"));
        assertEquals(CtlFormula.au(p, q), CtlParser.parse("A[ p U q ]"));
        assertEquals(CtlFormula.ag(CtlFormula.implies(p, CtlFormula.af(q))), CtlParser.parse("AG (p -> AF q)"));
    }

    @Test
    void toStringRoundTrips() {
        List<CtlFormula> formulas = List.of(
                p, CtlFormula.TRUE, CtlFormula.not(p), CtlFormula.and(p, q), CtlFormula.or(p, q),
                CtlFormula.implies(p, q), CtlFormula.ex(p), CtlFormula.eu(p, q), CtlFormula.au(p, q),
                CtlFormula.ag(p), CtlFormula.af(q), CtlFormula.eg(CtlFormula.ef(r)));
        for (CtlFormula f : formulas) {
            assertEquals(f, CtlParser.parse(f.toString()), "round trip of " + f);
        }
    }

    @Test
    void rejectsMalformedInput() {
        for (String bad : List.of("", "   ", "p &", "(p", "p)", "E[p q]", "E[p U q", "p q", "E p", "#", "->", "!")) {
            assertThrows(IllegalArgumentException.class, () -> CtlParser.parse(bad), "input: '" + bad + "'");
        }
        assertThrows(IllegalArgumentException.class, () -> CtlParser.parse(null));
    }
}