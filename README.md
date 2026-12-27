# Formal Verification Toolkit

A CTL model checker in Java that uses the marking algorithm, with a formula parser, a command line and exploration of B machines as automata.

[![CI](https://github.com/YBouzaiene/Formal-verification-toolkit/actions/workflows/ci.yml/badge.svg)](https://github.com/YBouzaiene/Formal-verification-toolkit/actions/workflows/ci.yml)
[![Java 17](https://img.shields.io/badge/java-17-orange.svg)](pom.xml)

**[Slides (PDF)](presentataion.pdf)**

## Key features

- CTL model checking by marking: the six course cases plus derived operators
- CTL parser and command-line interface
- B machines explored into automata and checked with the same engine
- Unit, differential, property and command-line tests

## Why model checking?

Model checking checks whether a finite-state system satisfies a temporal property.

Instead of testing selected inputs, it explores the model and verifies properties such as:

- Two processes never enter their critical sections at the same time.
- Every request eventually receives a response.
- A traffic light can always eventually become green.

A failing property has a counterexample, an execution showing why it is violated. This toolkit reports `TRUE` or `FALSE` together with the states that satisfy the formula; it does not yet build counterexample traces.

Model checking was developed by Edmund M. Clarke, E. Allen Emerson, and Joseph Sifakis. They received the **2007 ACM A.M. Turing Award** for developing model checking into an effective verification technology.

It is used in industry for hardware, software, protocols, and safety-critical systems, including chip verification and avionics software.

## How CTL model checking works

The model checker decomposes a CTL formula into smaller subformulas.

For each subformula, it computes the set of states where that subformula is true. Then it uses these sets to compute the next, larger subformula.

```mermaid
flowchart TD
    A[CTL formula] --> B[Parse formula]
    B --> C[Build syntax tree]
    C --> D[Process subformulas]
    D --> E[Mark states for each subformula]
    E --> F[Combine markings]
    F --> G{Initial state satisfies formula?}
    G -- Yes --> H[Property holds]
    G -- No --> I[Property fails]
    ```

Example: for the formula:

```text
AG AF green
```

the checker first computes the states where `AF green` holds, then computes the states where `AG AF green` holds.

```mermaid
flowchart LR
    A[green] --> B[AF green]
    B --> C[AG AF green]
    C --> D{Initial state marked?}
    D -- Yes --> E[Model satisfies formula]
    D -- No --> F[Property fails]
```

## Install, build and test

Requires JDK 17 and Maven.

```bash
git clone https://github.com/YBouzaiene/Formal-verification-toolkit.git
cd Formal-verification-toolkit
mvn -B verify
```

Coverage report:

```text
target/site/jacoco/index.html
```

Mutation testing:

```bash
mvn test-compile org.pitest:pitest-maven:mutationCoverage
```

PIT report:

```text
target/pit-reports
```

## Command line

After the build:

```bash
java -cp target/classes io.github.fvt.cli.Main traffic "AG AF green" "EF yellow"
java -cp target/classes io.github.fvt.cli.Main mutex "AG !(c1 & c2)" "AG (t1 -> AF c1)"
```

Exit codes:

- `0`: all formulas hold
- `1`: at least one formula fails
- `2`: error

## Layout

```text
src/main/java/io/github/fvt/model   automaton, transitions, examples
src/main/java/io/github/fvt/mc      CTL formulas, parser, model checker
src/main/java/io/github/fvt/cli     command line
src/test/java                       unit, differential, property, and CLI tests
b-method                            B machines, refinement, proof obligations
docs/theory                         theory notes
```

## Testing

- Unit tests for each marking case
- Regression test for the flaw in the literal pseudo-code of Case 6
- Differential tests against naive fixed-point computations on 400 random automata
- Property tests for the traffic-light and mutual-exclusion models

## B machines as automata

```bash
java -cp target/classes io.github.fvt.cli.BMain b-method/specs/MutexSimple.mch
java -cp target/classes io.github.fvt.cli.BMain b-method/specs/MutexSimple.mch "AG (p1_trying -> AF p1_critical)"
```

Propositions:

- `var_value`, for example `p1_critical`
- `inv_violated`
- `deadlock`

See `docs/theory/b-to-automaton.md`.

```mermaid
flowchart LR
    A[B machine] --> B[Extract variables]
    B --> C[Extract operations]
    C --> D[Generate states]
    D --> E[Generate transitions]
    E --> F[CTL automaton]
    F --> G[Model checker]
    G --> H[CTL result]
```

## CTL model checking by marking

Let:

$$
A = \lbrace Q, E, T, q_0, l \rbrace
$$

where:

- `Q`: set of states
- `E`: set of transition labels
- `T`: set of transitions
- `q0`: initial state
- `l`: labels each state with its atomic propositions

For a CTL formula `phi`, mark every state for every subformula `psi`:

- Mark `q` with `psi` if `q |= psi`
- Otherwise, mark `q` with `not psi`

The marking of `q.phi` uses the markings of its subformulas and the states reachable from `q`.

When marking for `phi` is complete:

$$
A \models \phi
$$

if the initial state `q0` is marked with `phi`.

```mermaid
flowchart TD
    S[Start] --> P[Parse CTL formula]
    P --> T[Build syntax tree]
    T --> L[Find smallest subformulas]
    L --> M[Mark states satisfying each subformula]
    M --> U{More subformulas?}
    U -- Yes --> M
    U -- No --> C[Check initial state]
    C --> R{Initial state marked with formula?}
    R -- Yes --> Y[Formula holds]
    R -- No --> N[Formula fails]
```

## The six marking cases

### Case 1: Atomic proposition

For `phi = p`:

```text
For every state q in Q:
    If p is in l(q):
        Mark q with phi
    Else:
        Mark q with not phi
```

A state satisfies an atomic proposition when that proposition is in its label.

```mermaid
flowchart LR
    A[State q] --> B{p in label of q?}
    B -- Yes --> C[Mark q with p]
    B -- No --> D[Mark q with not p]
```

### Case 2: Negation

For `phi = not psi`:

```text
marking(psi)

For every state q in Q:
    If q is marked with psi:
        Mark q with not phi
    Else:
        Mark q with phi
```

A state satisfies `not psi` when it does not satisfy `psi`.

```mermaid
flowchart LR
    A[Mark psi] --> B{q satisfies psi?}
    B -- Yes --> C[Mark q with not phi]
    B -- No --> D[Mark q with phi]
```

### Case 3: Conjunction

For `phi = psi1 and psi2`:

```text
marking(psi1)
marking(psi2)

For every state q in Q:
    If q is marked with psi1 and psi2:
        Mark q with phi
    Else:
        Mark q with not phi
```

A state satisfies `psi1 and psi2` when it satisfies both subformulas.

```mermaid
flowchart LR
    A[Mark psi1] --> C{q satisfies both?}
    B[Mark psi2] --> C
    C -- Yes --> D[Mark q with phi]
    C -- No --> E[Mark q with not phi]
```

### Case 4: Existential next

For `phi = EX psi`:

```text
marking(psi)

For every state q in Q:
    Mark q with not phi

For every transition (q, e, q') in T:
    If q' is marked with psi:
        Mark q with phi
```

A state satisfies `EX psi` when it has at least one successor satisfying `psi`.

```mermaid
flowchart LR
    A[q] -->|transition| B[q']
    B --> C{q' satisfies psi?}
    C -- Yes --> D[Mark q with EX psi]
    C -- No --> E[Do not mark q]
```

### Case 5: Existential until

For `phi = E psi1 U psi2`:

```text
marking(psi1)
marking(psi2)

For every state q in Q:
    Mark q with not phi
    q.dejavu := false

L := {}

For every state q in Q:
    If q is marked with psi2:
        L := L union {q}

While L is not empty:
    Take a state q from L
    L := L - {q}
    Mark q with phi

    For every transition (q', e, q) in T:
        If q'.dejavu = false:
            q'.dejavu := true
            If q' is marked with psi1:
                L := L union {q'}
```

A state satisfies `E psi1 U psi2` when there is at least one path where `psi2` eventually holds and `psi1` holds until then.

```mermaid
flowchart TD
    A[Start from states satisfying psi2] --> B[Add them to worklist L]
    B --> C{L empty?}
    C -- Yes --> Z[Stop]
    C -- No --> D[Remove state q from L]
    D --> E[Mark q with E psi1 U psi2]
    E --> F[Find predecessors of q]
    F --> G{Predecessor satisfies psi1?}
    G -- Yes --> H[Add predecessor to L]
    G -- No --> C
    H --> C
```

### Case 6: Universal until

For `phi = A psi1 U psi2`:

```text
marking(psi1)
marking(psi2)

L := {}

For every state q in Q:
    q.nb := degree(q)
    Mark q with not phi

For every state q in Q:
    If q is marked with psi2:
        L := L union {q}

While L is not empty:
    Take a state q from L
    L := L - {q}
    Mark q with phi

    For every transition (q', e, q) in T:
        q'.nb := q'.nb - 1
        If q'.nb = 0
           and q' is marked with psi1
           and q' is marked with not phi:
            L := L union {q'}
```

A state satisfies `A psi1 U psi2` when, on every path, `psi2` eventually holds and `psi1` holds until then.

```mermaid
flowchart TD
    A[Start from states satisfying psi2] --> B[Add them to worklist L]
    B --> C{L empty?}
    C -- Yes --> Z[Stop]
    C -- No --> D[Remove state q from L]
    D --> E[Mark q with A psi1 U psi2]
    E --> F[Find predecessors of q]
    F --> G[Decrease predecessor counter]
    G --> H{All successors processed?}
    H -- No --> C
    H -- Yes --> I{Predecessor satisfies psi1?}
    I -- Yes --> J[Add predecessor to L]
    I -- No --> C
    J --> C
```

`q.nb` starts as the number of outgoing transitions of `q`, so a predecessor is marked only after all of its successors have been processed.

**Note:** applied literally, this pseudo-code can process a state satisfying `psi2` twice (it is queued at the start and again when its counter reaches 0), which decrements the counters of its predecessors twice. The toolkit keeps a set of queued states to prevent this and has a regression test for it.

## Derived operators

| Operator | Meaning | Definition |
|---|---|---|
| `EF p` | There exists a path where `p` eventually holds | `E true U p` |
| `AF p` | On every path, `p` eventually holds | `A true U p` |
| `EG p` | There exists a path where `p` always holds | dual of `AF not p` |
| `AG p` | On every path, `p` always holds | dual of `EF not p` |
| `AX p` | On every path, the next state satisfies `p` | dual of `EX not p` |
| `AU` | Universal until | Case 6 |
| `EU` | Existential until | Case 5 |

## Examples

### Traffic light

```mermaid
stateDiagram-v2
    [*] --> Red
    Red --> Green
    Green --> Yellow
    Yellow --> Red
```

Properties:

```text
AG AF green
EF yellow
```

- `AG AF green`: from every state, the light can always eventually become green.
- `EF yellow`: there exists a path where the light eventually becomes yellow.

### Mutual exclusion

```mermaid
stateDiagram-v2
    direction LR
    [*] --> Idle1
    Idle1 --> Trying1: request
    Trying1 --> Critical1: enter
    Critical1 --> Idle1: release

    [*] --> Idle2
    Idle2 --> Trying2: request
    Trying2 --> Critical2: enter
    Critical2 --> Idle2: release
```

Mutual exclusion:

```text
AG !(c1 & c2)
```

Meaning: both processes are never in their critical sections at the same time.

Liveness:

```text
AG (t1 -> AF c1)
```

Meaning: whenever process 1 tries to enter its critical section, it eventually does. On the built-in `mutex` model this property is **false**: the model has no fairness constraint, so process 2 can enter again and again. The mutual exclusion property holds.

## Real-world use

Model checking is used to verify hardware designs, communication protocols, embedded software, and safety-critical systems. For example, Intel has used the NuSMV model checker for hardware verification.

For a mutual-exclusion protocol, checking:

```text
AG !(c1 & c2)
```

can detect a sequence of actions where both processes enter their critical sections. A counterexample would make such an error concrete and easier to fix.

```mermaid
flowchart LR
    A[Model the system] --> B[Write CTL properties]
    B --> C[Run model checker]
    C --> D{Property holds?}
    D -- Yes --> E[Verified]
    D -- No --> F[Property fails]
    F --> G[Fix model or design]
    G --> A
```
