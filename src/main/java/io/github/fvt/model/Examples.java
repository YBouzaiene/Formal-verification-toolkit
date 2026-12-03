package io.github.fvt.model;

import java.util.List;

/** Ready-made models used by the CLI and the tests. */
public final class Examples {
    private Examples() {
    }

    public static List<String> names() {
        return List.of("traffic", "mutex");
    }

    public static Automaton byName(String name) {
        if ("traffic".equals(name)) {
            return traffic();
        }
        if ("mutex".equals(name)) {
            return mutex();
        }
        throw new IllegalArgumentException("unknown example: " + name + " (available: " + names() + ")");
    }

    /** red -> green -> yellow -> red. Mirrors b-method/specs/TrafficLight.mch. */
    public static Automaton traffic() {
        return new Automaton()
                .addState("red").addState("green").addState("yellow")
                .label("red", "red").label("green", "green").label("yellow", "yellow")
                .addTransition("red", "go", "green")
                .addTransition("green", "slow", "yellow")
                .addTransition("yellow", "stop", "red")
                .setInitial("red");
    }

    /** Two processes with a critical section (no deadlock, mutual exclusion holds, starvation possible). */
    public static Automaton mutex() {
        Automaton a = new Automaton();
        for (String s : new String[] {"s0", "s1", "s2", "s3", "s4", "s5", "s6", "s7"}) {
            a.addState(s);
        }
        a.label("s0", "n1", "n2").label("s1", "t1", "n2").label("s2", "n1", "t2").label("s3", "t1", "t2")
                .label("s4", "c1", "n2").label("s5", "n1", "c2").label("s6", "c1", "t2").label("s7", "t1", "c2");
        a.addTransition("s0", "try1", "s1").addTransition("s0", "try2", "s2")
                .addTransition("s1", "try2", "s3").addTransition("s1", "enter1", "s4")
                .addTransition("s2", "try1", "s3").addTransition("s2", "enter2", "s5")
                .addTransition("s3", "enter1", "s6").addTransition("s3", "enter2", "s7")
                .addTransition("s4", "leave1", "s0").addTransition("s4", "try2", "s6")
                .addTransition("s5", "leave2", "s0").addTransition("s5", "try1", "s7")
                .addTransition("s6", "leave1", "s2").addTransition("s7", "leave2", "s1");
        return a.setInitial("s0");
    }
}