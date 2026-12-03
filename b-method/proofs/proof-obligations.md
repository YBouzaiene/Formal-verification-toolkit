# Proof obligations (by hand)

## TrafficLight

- Initialisation: light := red establishes light : COLOR. Trivial.
- next: under each guard the assigned value is in COLOR, so light : COLOR is preserved.
- Refinement TrafficLight_r: the gluing invariant links n and light by equivalences.
  Initialisation: n = 0 and light = red, so the gluing invariant holds.
  next: if n = 0 then n becomes 1 and light becomes green (n = 1 <=> light = green holds);
  if n = 1 then n = 2 and yellow; if n = 2 then n = 0 and red. All three cases preserve the invariant.
- getLight returns the same colour as the abstract operation under the gluing invariant.

## Mutex

- Invariant: at most one process is critical.
- Initialisation: PROC * {idle} has no critical process, so the cardinality is 0.
- try, leave: they never create a critical process (leave removes one), so the invariant is preserved.
- enter: the precondition st~[{critical}] = {} guarantees that nobody is critical before the
  assignment, so exactly one process is critical afterwards and card <= 1 holds.

## Link with the Java toolkit

The B machines correspond to the transition systems in io.github.fvt.model.Examples.
The B invariant of Mutex is the CTL safety property  AG !(c1 & c2)  checked in ExamplesPropertiesTest.
The tool Atelier B or ProB can be used to discharge the obligations mechanically.