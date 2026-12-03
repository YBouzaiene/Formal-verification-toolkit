# From a B machine to an automaton

A B machine describes a state space (variables and an invariant), an initial state and operations
guarded by SELECT. The reachable part of this state space is a labelled transition system
A = (Q, E, T, q0, l), which is exactly the input of the CTL marking algorithm.

| B concept | Automaton |
|---|---|
| assignment of all variables in INITIALISATION | initial state q0 |
| valuation of the variables | state in Q |
| operation name | transition label in E |
| operation enabled by its guard, applying its assignments | transition (q, op, q') |
| variable = value | proposition var_value in l(q) |
| invariant false in a state | proposition inv_violated |
| no operation enabled | proposition deadlock |

Properties:
- invariant preservation: AG !inv_violated
- deadlock freedom: AG !deadlock
- reachability and liveness: any CTL formula, for example AG (p1_trying -> AF p1_critical)

Semantics: assignments joined by || are evaluated in parallel (right-hand sides in the old state).
A SELECT with several WHEN branches is a nondeterministic choice between all enabled branches.

Supported subset: enumerated SETS, integer and enumerated variables, + and -, comparison operators,
or, &, =>, not, membership in a set or an interval a..b, skip. Not supported: functions, relations,
PRE, operation outputs, REFINEMENT. The exploration is explicit-state and bounded (100000 states by default).
This is a model-checking approach: a proof by invariant (Atelier B) covers all states symbolically,
while this tool explores the reachable states of one concrete machine.