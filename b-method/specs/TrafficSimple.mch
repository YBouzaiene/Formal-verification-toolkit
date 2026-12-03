MACHINE TrafficSimple
SETS COLOR = {red, green, yellow}
VARIABLES light
INVARIANT light : COLOR
INITIALISATION light := red
OPERATIONS
  go = SELECT light = red THEN light := green END;
  slow = SELECT light = green THEN light := yellow END;
  stop = SELECT light = yellow THEN light := red END
END