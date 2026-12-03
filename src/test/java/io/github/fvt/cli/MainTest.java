package io.github.fvt.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class MainTest {
    private final ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errBuf = new ByteArrayOutputStream();

    private int run(String... args) {
        return Main.run(args, new PrintStream(outBuf, true, StandardCharsets.UTF_8),
                new PrintStream(errBuf, true, StandardCharsets.UTF_8));
    }

    private String out() {
        return outBuf.toString(StandardCharsets.UTF_8);
    }

    private String err() {
        return errBuf.toString(StandardCharsets.UTF_8);
    }

    @Test
    void allTrueGivesExitCodeZero() {
        assertEquals(0, run("traffic", "AG AF green", "EF yellow"));
        assertTrue(out().contains("TRUE   AG AF green"));
    }

    @Test
    void falseFormulaGivesExitCodeOne() {
        assertEquals(1, run("mutex", "AG (t1 -> AF c1)"));
        assertTrue(out().contains("FALSE  AG (t1 -> AF c1)"));
    }

    @Test
    void badFormulaGivesExitCodeTwo() {
        assertEquals(2, run("traffic", "AG ("));
        assertTrue(err().contains("error in"));
    }

    @Test
    void unknownExampleGivesExitCodeTwo() {
        assertEquals(2, run("nope", "true"));
        assertTrue(err().contains("unknown example"));
    }

    @Test
    void missingArgumentsPrintUsage() {
        assertEquals(2, run());
        assertTrue(err().contains("usage"));
        assertEquals(2, run("traffic"));
    }
}