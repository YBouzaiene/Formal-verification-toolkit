MACHINE Counter
VARIABLES n
INVARIANT n : 0..3
INITIALISATION n := 0
OPERATIONS
  inc = SELECT n < 3 THEN n := n + 1 END;
  dec = SELECT n > 0 THEN n := n - 1 END;
  reset = SELECT n > 0 THEN n := 0 END
END