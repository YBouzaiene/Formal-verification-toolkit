package io.github.fvt.mc;

import java.util.Objects;

/**
 * CTL formulas. The marking algorithm of the course handles six cases
 * (Atom, Not, And, EX, EU, AU); True is a convenience constant and every other
 * operator is derived from these by equivalences.
 */
public sealed interface CtlFormula
        permits CtlFormula.True, CtlFormula.Atom, CtlFormula.Not, CtlFormula.And,
                CtlFormula.EX, CtlFormula.EU, CtlFormula.AU {

    CtlFormula TRUE = new True();

    record True() implements CtlFormula {
        @Override
        public String toString() {
            return "true";
        }
    }

    record Atom(String name) implements CtlFormula {
        public Atom {
            Objects.requireNonNull(name, "name");
            if (name.isBlank()) {
                throw new IllegalArgumentException("proposition name must not be blank");
            }
        }

        @Override
        public String toString() {
            return name;
        }
    }

    record Not(CtlFormula f) implements CtlFormula {
        public Not {
            Objects.requireNonNull(f);
        }

        @Override
        public String toString() {
            return "!" + f;
        }
    }

    record And(CtlFormula left, CtlFormula right) implements CtlFormula {
        public And {
            Objects.requireNonNull(left);
            Objects.requireNonNull(right);
        }

        @Override
        public String toString() {
            return "(" + left + " & " + right + ")";
        }
    }

    record EX(CtlFormula f) implements CtlFormula {
        public EX {
            Objects.requireNonNull(f);
        }

        @Override
        public String toString() {
            return "EX " + f;
        }
    }

    record EU(CtlFormula left, CtlFormula right) implements CtlFormula {
        public EU {
            Objects.requireNonNull(left);
            Objects.requireNonNull(right);
        }

        @Override
        public String toString() {
            return "E[" + left + " U " + right + "]";
        }
    }

    record AU(CtlFormula left, CtlFormula right) implements CtlFormula {
        public AU {
            Objects.requireNonNull(left);
            Objects.requireNonNull(right);
        }

        @Override
        public String toString() {
            return "A[" + left + " U " + right + "]";
        }
    }

    // ---- core factories ----
    static CtlFormula atom(String name) { return new Atom(name); }
    static CtlFormula not(CtlFormula f) { return new Not(f); }
    static CtlFormula and(CtlFormula l, CtlFormula r) { return new And(l, r); }
    static CtlFormula ex(CtlFormula f) { return new EX(f); }
    static CtlFormula eu(CtlFormula l, CtlFormula r) { return new EU(l, r); }
    static CtlFormula au(CtlFormula l, CtlFormula r) { return new AU(l, r); }

    // ---- derived operators ----
    static CtlFormula or(CtlFormula l, CtlFormula r) { return not(and(not(l), not(r))); }
    static CtlFormula implies(CtlFormula l, CtlFormula r) { return or(not(l), r); }
    static CtlFormula ef(CtlFormula f) { return eu(TRUE, f); }
    static CtlFormula af(CtlFormula f) { return au(TRUE, f); }
    static CtlFormula ax(CtlFormula f) { return not(ex(not(f))); }
    static CtlFormula eg(CtlFormula f) { return not(af(not(f))); }
    static CtlFormula ag(CtlFormula f) { return not(ef(not(f))); }
}