MACHINE MutexSimple
SETS STATUS = {idle, trying, critical}
VARIABLES p1, p2
INVARIANT p1 : STATUS & p2 : STATUS & not(p1 = critical & p2 = critical)
INITIALISATION p1 := idle || p2 := idle
OPERATIONS
  try1 = SELECT p1 = idle THEN p1 := trying END;
  enter1 = SELECT p1 = trying & p2 /= critical THEN p1 := critical END;
  leave1 = SELECT p1 = critical THEN p1 := idle END;
  try2 = SELECT p2 = idle THEN p2 := trying END;
  enter2 = SELECT p2 = trying & p1 /= critical THEN p2 := critical END;
  leave2 = SELECT p2 = critical THEN p2 := idle END
END