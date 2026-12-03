package io.github.fvt.cli;

import io.github.fvt.mc.CtlFormula;
import io.github.fvt.mc.CtlModelChecker;
import io.github.fvt.mc.CtlParser;
import io.github.fvt.model.Automaton;
import io.github.fvt.model.Examples;

import java.io.PrintStream;
import java.util.TreeSet;

/** Usage: Main EXAMPLE "CTL formula" ["CTL formula" ...]. Exit code: 0 all true, 1 some false, 2 error. */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    public static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length < 2) {
            err.println("usage: Main <example> <formula> [<formula> ...]");
            err.println("examples: " + Examples.names());
            err.println("syntax: p, !f, f & g, f | g, f -> g, EX f, AX f, EF f, AF f, EG f, AG f, E[f U g], A[f U g]");
            return 2;
        }
        Automaton automaton;
        try {
            automaton = Examples.byName(args[0]);
        } catch (IllegalArgumentException e) {
            err.println(e.getMessage());
            return 2;
        }
        CtlModelChecker checker = new CtlModelChecker(automaton);
        boolean error = false;
        boolean anyFalse = false;
        for (int i = 1; i < args.length; i++) {
            try {
                CtlFormula f = CtlParser.parse(args[i]);
                boolean ok = checker.holds(f);
                anyFalse |= !ok;
                out.println((ok ? "TRUE   " : "FALSE  ") + args[i]
                        + "   states: " + new TreeSet<>(checker.mark(f)));
            } catch (IllegalArgumentException e) {
                err.println("error in '" + args[i] + "': " + e.getMessage());
                error = true;
            }
        }
        if (error) {
            return 2;
        }
        return anyFalse ? 1 : 0;
    }
}