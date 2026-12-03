# Formal Verification Toolkit

Java 17 / Maven toolkit for formal methods:

- CTL model checking by marking (the six cases of the course, plus derived operators)
- A CTL parser and a command line interface
- B-method specifications and a refinement (folder b-method)

## Build and test

    mvn -B verify

The coverage report is in target/site/jacoco/index.html.

Mutation testing with PIT:

    mvn test-compile org.pitest:pitest-maven:mutationCoverage

The report is in target/pit-reports.

## Command line

    java -cp target/classes io.github.fvt.cli.Main traffic "AG AF green" "EF yellow"
    java -cp target/classes io.github.fvt.cli.Main mutex "AG !(c1 & c2)" "AG (t1 -> AF c1)"

Exit code: 0 if all formulas hold, 1 if one fails, 2 on errors.

## Layout

    src/main/java/io/github/fvt/model   automaton, transitions, examples
    src/main/java/io/github/fvt/mc      CTL formulas, parser, model checker
    src/main/java/io/github/fvt/cli     command line
    src/test/java                       unit, differential and CLI tests
    b-method                            B machines, refinement, proof obligations
    docs/theory                         theory notes

## Testing

Unit tests for each marking case, a regression test for a flaw in the literal pseudo-code of case 6,
differential tests against naive fixed-point computations on 400 random automata, and
property tests on the traffic light and mutual exclusion models.
## B machines as automata

The B subset interpreter converts a machine into an automaton and checks CTL properties on it
(invariant, deadlock freedom, liveness):

    java -cp target/classes io.github.fvt.cli.BMain b-method/specs/MutexSimple.mch
    java -cp target/classes io.github.fvt.cli.BMain b-method/specs/MutexSimple.mch "AG (p1_trying -> AF p1_critical)"

Propositions: var_value (for example p1_critical), inv_violated, deadlock. See docs/theory/b-to-automaton.md.
