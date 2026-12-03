# CTL model checking by marking

Source: R. Drira, ENSI-GLII, chapter 2 (Model checking).

The automaton is A = (Q, E, T, q0, l). For every sub-formula psi of phi, each state is marked
with psi if and only if the state satisfies psi. A satisfies phi if q0 is marked with phi.

| Case | Formula | Procedure (class CtlModelChecker) |
|---|---|---|
| 1 | p | mark q if p is in l(q) |
| 2 | not psi | mark q if q is not marked psi |
| 3 | psi1 and psi2 | mark q if it is marked with both |
| 4 | EX psi | mark q if some transition (q, e, q') leads to a state marked psi |
| 5 | E[psi1 U psi2] | backward search from psi2-states through predecessors marked psi1 |
| 6 | A[psi1 U psi2] | counter nb(q) = degree(q); decrement per marked successor; at 0 and psi1, mark q |

Derived operators: or, implies, EF f = E[true U f], AF f = A[true U f], AX f = not EX not f,
EG f = not AF not f, AG f = not EF not f.

Implementation notes:
- Case 6 uses a set of queued states so that a psi2-state is never processed twice.
- Deadlock states: A[psi1 U psi2] is false at a deadlock state not satisfying psi2; AX is vacuously true there.
- Complexity: O(|phi| * (|Q| + |T|)).

Testing strategy: unit tests per case, regression test for case 6, differential testing against naive
fixed points on random automata, property tests on the examples, CLI tests, JaCoCo coverage and PIT mutation testing.