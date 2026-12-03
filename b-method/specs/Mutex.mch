MACHINE
    Mutex
SETS
    PROC = {p1, p2};
    STATUS = {idle, trying, critical}
VARIABLES
    st
INVARIANT
    st : PROC --> STATUS &
    card(st~[{critical}]) <= 1
INITIALISATION
    st := PROC * {idle}
OPERATIONS
    try(pp) =
        PRE pp : PROC & st(pp) = idle
        THEN st(pp) := trying
        END;
    enter(pp) =
        PRE pp : PROC & st(pp) = trying & st~[{critical}] = {}
        THEN st(pp) := critical
        END;
    leave(pp) =
        PRE pp : PROC & st(pp) = critical
        THEN st(pp) := idle
        END
END