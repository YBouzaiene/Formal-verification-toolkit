MACHINE
    TrafficLight
SETS
    COLOR = {red, green, yellow}
VARIABLES
    light
INVARIANT
    light : COLOR
INITIALISATION
    light := red
OPERATIONS
    next =
        SELECT light = red THEN light := green
        WHEN light = green THEN light := yellow
        WHEN light = yellow THEN light := red
        END;
    cc <-- getLight =
        cc := light
END