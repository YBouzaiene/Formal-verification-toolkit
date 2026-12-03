package io.github.fvt.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

class AutomatonTest {

    @Test
    void buildsAndQueries() {
        Automaton a = new Automaton().addState("a").addState("b")
                .addTransition("a", "go", "b").setInitial("a").label("a", "p", "q");
        assertEquals(Set.of("a", "b"), a.states());
        assertEquals("a", a.initial());
        assertEquals(Set.of("p", "q"), a.propositions("a"));
        assertEquals(1, a.degree("a"));
        assertEquals(0, a.degree("b"));
        assertEquals(1, a.incoming("b").size());
        assertEquals(1, a.transitions().size());
        assertEquals(Set.of("b"), a.deadlocks());
    }

    @Test
    void addStateIsIdempotent() {
        Automaton a = new Automaton().addState("a").addState("a");
        assertEquals(1, a.states().size());
    }

    @Test
    void rejectsUnknownStates() {
        Automaton a = new Automaton().addState("a");
        assertThrows(IllegalArgumentException.class, () -> a.addTransition("a", "e", "zzz"));
        assertThrows(IllegalArgumentException.class, () -> a.addTransition("zzz", "e", "a"));
        assertThrows(IllegalArgumentException.class, () -> a.setInitial("zzz"));
        assertThrows(IllegalArgumentException.class, () -> a.label("zzz", "p"));
        assertThrows(IllegalArgumentException.class, () -> a.degree("zzz"));
        assertThrows(IllegalArgumentException.class, () -> a.propositions(null));
    }

    @Test
    void rejectsBlankAndNullStates() {
        Automaton a = new Automaton();
        assertThrows(IllegalArgumentException.class, () -> a.addState(" "));
        assertThrows(NullPointerException.class, () -> a.addState(null));
    }

    @Test
    void initialStateMustBeDefined() {
        assertThrows(IllegalStateException.class, () -> new Automaton().addState("a").initial());
    }

    @Test
    void viewsAreUnmodifiable() {
        Automaton a = new Automaton().addState("a");
        assertThrows(UnsupportedOperationException.class, () -> a.states().add("x"));
        assertThrows(UnsupportedOperationException.class, () -> a.transitions().clear());
        assertThrows(UnsupportedOperationException.class, () -> a.propositions("a").add("p"));
    }

    @Test
    void transitionRejectsNull() {
        assertThrows(NullPointerException.class, () -> new Transition(null, "e", "b"));
        assertThrows(NullPointerException.class, () -> new Transition("a", null, "b"));
        assertThrows(NullPointerException.class, () -> new Transition("a", "e", null));
        assertTrue(new Transition("a", "e", "b").equals(new Transition("a", "e", "b")));
    }
}