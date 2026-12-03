package io.github.fvt.cli;

import io.github.fvt.bmethod.BMachine;
import io.github.fvt.bmethod.BParser;
import io.github.fvt.bmethod.BToAutomaton;
import io.github.fvt.mc.CtlFormula;
import io.github.fvt.mc.CtlModelChecker;
import io.github.fvt.mc.CtlParser;
import io.github.fvt.model.Automaton;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.TreeSet;

/**
 * Usage: BMain machine.mch ["CTL formula" ...]. Without formulas, checks the invariant (AG !inv_violated)
 * and deadlock freedom (AG !deadlock). Exit code: 0 all true, 1 some false, 2 error.
 */
public final class BMain {
    private BMain() {
    }

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    public static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length < 1) {
            err.println("usage: BMain <machine.mch> [<formula> ...]");
            err.println("propositions: var_value, inv_violated, deadlock");
            return 2;
        }
        BMachine machine;
        Automaton automaton;
        try {
            machine = BParser.parse(Files.readString(Path.of(args[0])));
            automaton = BToAutomaton.convert(machine);
        } catch (IOException e) {
            err.println("cannot read " + args[0] + ": " + e.getMessage());
            return 2;
        } catch (IllegalArgumentException | IllegalStateException e) {
            err.println("error in machine: " + e.getMessage());
            return 2;
        }
        out.println(machine.name() + ": " + automaton.states().size() + " states, "
                + automaton.transitions().size() + " transitions, "
                + automaton.deadlocks().size() + " deadlocks");
        String[] formulas = args.length > 1
                ? java.util.Arrays.copyOfRange(args, 1, args.length)
                : new String[] {"AG !inv_violated", "AG !deadlock"};
        CtlModelChecker checker = new CtlModelChecker(automaton);
        boolean error = false;
        boolean anyFalse = false;
        for (String text : formulas) {
            try {
                CtlFormula f = CtlParser.parse(text);
                boolean ok = checker.holds(f);
                anyFalse |= !ok;
                out.println((ok ? "TRUE   " : "FALSE  ") + text
                        + "   states: " + new TreeSet<>(checker.mark(f)));
            } catch (IllegalArgumentException e) {
                err.println("error in '" + text + "': " + e.getMessage());
                error = true;
            }
        }
        if (error) {
            return 2;
        }
        return anyFalse ? 1 : 0;
    }
}