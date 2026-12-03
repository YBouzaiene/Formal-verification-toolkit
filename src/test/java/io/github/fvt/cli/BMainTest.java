package io.github.fvt.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BMainTest {
    private static final String MUTEX = "b-method/specs/MutexSimple.mch";
    private final ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errBuf = new ByteArrayOutputStream();

    private int run(String... args) {
        return BMain.run(args, new PrintStream(outBuf, true, StandardCharsets.UTF_8),
                new PrintStream(errBuf, true, StandardCharsets.UTF_8));
    }

    private String out() {
        return outBuf.toString(StandardCharsets.UTF_8);
    }

    private String err() {
        return errBuf.toString(StandardCharsets.UTF_8);
    }

    @Test
    void defaultChecksPassOnMutex() {
        assertEquals(0, run(MUTEX));
        assertTrue(out().contains("8 states, 14 transitions, 0 deadlocks"));
        assertTrue(out().contains("TRUE   AG !inv_violated"));
        assertTrue(out().contains("TRUE   AG !deadlock"));
    }

    @Test
    void falseFormulaGivesExitCodeOne() {
        assertEquals(1, run(MUTEX, "AG (p1_trying -> AF p1_critical)"));
        assertTrue(out().contains("FALSE  AG (p1_trying -> AF p1_critical)"));
    }

    @Test
    void badFormulaGivesExitCodeTwo() {
        assertEquals(2, run(MUTEX, "AG ("));
        assertTrue(err().contains("error in"));
    }

    @Test
    void missingFileGivesExitCodeTwo() {
        assertEquals(2, run("b-method/specs/does-not-exist.mch"));
        assertTrue(err().contains("cannot read"));
    }

    @Test
    void invalidMachineGivesExitCodeTwo(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("bad.mch");
        Files.writeString(file, "MACHINE broken");
        assertEquals(2, run(file.toString()));
        assertTrue(err().contains("error in machine"));
    }

    @Test
    void noArgumentsPrintUsage() {
        assertEquals(2, run());
        assertTrue(err().contains("usage"));
    }
}