package io.github.fvt.bmethod;

import io.github.fvt.bmethod.BMachine.Branch;
import io.github.fvt.bmethod.BMachine.Expr;
import io.github.fvt.bmethod.BMachine.Operation;
import io.github.fvt.bmethod.BMachine.Pred;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Parser for a subset of the B language.
 * <pre>
 * MACHINE name
 * SETS S = {a, b}; T = {c, d}
 * VARIABLES x, y
 * INVARIANT predicate
 * INITIALISATION x := 0 || y := a
 * OPERATIONS
 *   op = SELECT predicate THEN x := x + 1 WHEN predicate THEN skip END;
 *   op2 = skip
 * END
 * </pre>
 * Predicates: or, &amp;, =&gt;, not(p), = /= &lt; &gt; &lt;= &gt;=, "e : SET", "e : lo..hi", parentheses.
 */
public final class BParser {
    private static final Set<String> RESERVED = Set.of("MACHINE", "SETS", "VARIABLES", "INVARIANT",
            "INITIALISATION", "OPERATIONS", "END", "SELECT", "THEN", "WHEN", "skip", "not", "or");

    private final List<String> tokens;
    private int pos;
    private final Map<String, List<String>> sets = new LinkedHashMap<>();
    private final Set<String> elements = new HashSet<>();
    private final Set<String> variables = new LinkedHashSet<>();

    private BParser(List<String> tokens) {
        this.tokens = tokens;
    }

    public static BMachine parse(String text) {
        if (text == null) {
            throw new IllegalArgumentException("machine text must not be null");
        }
        return new BParser(tokenize(text)).machine();
    }

    // ---------------- tokenizer ----------------

    private static List<String> tokenize(String text) {
        List<String> t = new ArrayList<>();
        String[] twoChar = {":=", "..", "/=", "<=", ">=", "||", "=>"};
        String singles = "=<>+-(){},;&:|";
        int i = 0;
        int n = text.length();
        while (i < n) {
            char c = text.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }
            if (c == '/' && i + 1 < n && text.charAt(i + 1) == '*') {
                int end = text.indexOf("*/", i + 2);
                if (end < 0) {
                    throw new IllegalArgumentException("unterminated comment");
                }
                i = end + 2;
                continue;
            }
            if (Character.isLetter(c) || c == '_') {
                int j = i;
                while (j < n && (Character.isLetterOrDigit(text.charAt(j)) || text.charAt(j) == '_')) {
                    j++;
                }
                t.add(text.substring(i, j));
                i = j;
                continue;
            }
            if (Character.isDigit(c)) {
                int j = i;
                while (j < n && Character.isDigit(text.charAt(j))) {
                    j++;
                }
                t.add(text.substring(i, j));
                i = j;
                continue;
            }
            boolean matched = false;
            for (String op : twoChar) {
                if (text.startsWith(op, i)) {
                    t.add(op);
                    i += 2;
                    matched = true;
                    break;
                }
            }
            if (matched) {
                continue;
            }
            if (singles.indexOf(c) >= 0) {
                t.add(String.valueOf(c));
                i++;
                continue;
            }
            throw new IllegalArgumentException("unexpected character '" + c + "'");
        }
        return t;
    }

    // ---------------- token helpers ----------------

    private String peek() {
        return pos < tokens.size() ? tokens.get(pos) : null;
    }

    private String next() {
        if (pos >= tokens.size()) {
            throw new IllegalArgumentException("unexpected end of input");
        }
        return tokens.get(pos++);
    }

    private boolean accept(String s) {
        if (s.equals(peek())) {
            pos++;
            return true;
        }
        return false;
    }

    private void expect(String s) {
        if (!accept(s)) {
            String found = peek() == null ? "end of input" : "'" + peek() + "'";
            throw new IllegalArgumentException("expected '" + s + "' but found " + found);
        }
    }

    private static boolean isIdentifier(String t) {
        return t != null && !t.isEmpty() && (Character.isLetter(t.charAt(0)) || t.charAt(0) == '_');
    }

    private static boolean isNumber(String t) {
        return t != null && !t.isEmpty() && Character.isDigit(t.charAt(0));
    }

    private String ident() {
        String t = next();
        if (!isIdentifier(t) || RESERVED.contains(t)) {
            throw new IllegalArgumentException("identifier expected but found '" + t + "'");
        }
        return t;
    }

    // ---------------- grammar ----------------

    private BMachine machine() {
        expect("MACHINE");
        String name = ident();
        if (accept("SETS")) {
            do {
                String setName = ident();
                if (sets.containsKey(setName)) {
                    throw new IllegalArgumentException("duplicate set " + setName);
                }
                expect("=");
                expect("{");
                List<String> els = new ArrayList<>();
                do {
                    String e = ident();
                    if (!elements.add(e)) {
                        throw new IllegalArgumentException("duplicate element " + e);
                    }
                    els.add(e);
                } while (accept(","));
                expect("}");
                sets.put(setName, els);
            } while (accept(";"));
        }
        expect("VARIABLES");
        do {
            String v = ident();
            if (!variables.add(v) || elements.contains(v) || sets.containsKey(v)) {
                throw new IllegalArgumentException("invalid or duplicate variable " + v);
            }
        } while (accept(","));
        expect("INVARIANT");
        Pred invariant = pred();
        expect("INITIALISATION");
        Map<String, Expr> init = assigns();
        List<Operation> ops = new ArrayList<>();
        Set<String> names = new HashSet<>();
        if (accept("OPERATIONS")) {
            do {
                Operation o = operation();
                if (!names.add(o.name())) {
                    throw new IllegalArgumentException("duplicate operation " + o.name());
                }
                ops.add(o);
            } while (accept(";"));
        }
        expect("END");
        if (pos != tokens.size()) {
            throw new IllegalArgumentException("unexpected input after END: '" + peek() + "'");
        }
        return new BMachine(name, sets, new ArrayList<>(variables), invariant, init, ops);
    }

    private Operation operation() {
        String name = ident();
        expect("=");
        List<Branch> branches = new ArrayList<>();
        if (accept("skip")) {
            branches.add(new Branch(s -> true, new LinkedHashMap<>()));
            return new Operation(name, branches);
        }
        expect("SELECT");
        Pred guard = pred();
        expect("THEN");
        branches.add(new Branch(guard, assigns()));
        while (accept("WHEN")) {
            Pred g = pred();
            expect("THEN");
            branches.add(new Branch(g, assigns()));
        }
        expect("END");
        return new Operation(name, branches);
    }

    private Map<String, Expr> assigns() {
        Map<String, Expr> result = new LinkedHashMap<>();
        do {
            if (accept("skip")) {
                continue;
            }
            String v = ident();
            if (!variables.contains(v)) {
                throw new IllegalArgumentException("assignment to unknown variable " + v);
            }
            expect(":=");
            Expr e = expr();
            if (result.put(v, e) != null) {
                throw new IllegalArgumentException("variable " + v + " assigned twice");
            }
        } while (accept("||"));
        return result;
    }

    // ---------------- predicates ----------------

    private Pred pred() {
        Pred left = orPred();
        if (accept("=>")) {
            Pred l = left;
            Pred r = pred();
            return s -> !l.eval(s) || r.eval(s);
        }
        return left;
    }

    private Pred orPred() {
        Pred left = andPred();
        while (accept("or")) {
            Pred l = left;
            Pred r = andPred();
            left = s -> l.eval(s) || r.eval(s);
        }
        return left;
    }

    private Pred andPred() {
        Pred left = notPred();
        while (accept("&")) {
            Pred l = left;
            Pred r = notPred();
            left = s -> l.eval(s) && r.eval(s);
        }
        return left;
    }

    private Pred notPred() {
        if (accept("not")) {
            expect("(");
            Pred p = pred();
            expect(")");
            return s -> !p.eval(s);
        }
        return primary();
    }

    private Pred primary() {
        if ("(".equals(peek())) {
            int save = pos;
            try {
                next();
                Pred p = pred();
                expect(")");
                return p;
            } catch (IllegalArgumentException e) {
                pos = save;
            }
        }
        Expr left = expr();
        String op = peek();
        if (":".equals(op)) {
            next();
            return membership(left);
        }
        if ("=".equals(op) || "/=".equals(op) || "<".equals(op) || ">".equals(op)
                || "<=".equals(op) || ">=".equals(op)) {
            next();
            Expr right = expr();
            return compare(op, left, right);
        }
        throw new IllegalArgumentException("comparison or membership expected but found "
                + (op == null ? "end of input" : "'" + op + "'"));
    }

    private Pred membership(Expr value) {
        String t = peek();
        if (t != null && sets.containsKey(t)) {
            next();
            Set<String> members = new HashSet<>(sets.get(t));
            return s -> members.contains(value.eval(s));
        }
        Expr lo = expr();
        expect("..");
        Expr hi = expr();
        int low = asInt(lo.eval(Map.of()));
        int high = asInt(hi.eval(Map.of()));
        return s -> {
            Object v = value.eval(s);
            return v instanceof Integer i && i >= low && i <= high;
        };
    }

    private static Pred compare(String op, Expr l, Expr r) {
        return s -> {
            Object a = l.eval(s);
            Object b = r.eval(s);
            if ("=".equals(op)) {
                return a.equals(b);
            }
            if ("/=".equals(op)) {
                return !a.equals(b);
            }
            int c = Integer.compare(asInt(a), asInt(b));
            return switch (op) {
                case "<" -> c < 0;
                case ">" -> c > 0;
                case "<=" -> c <= 0;
                default -> c >= 0;
            };
        };
    }

    // ---------------- expressions ----------------

    private Expr expr() {
        Expr left = term();
        while (true) {
            if (accept("+")) {
                Expr l = left;
                Expr r = term();
                left = s -> asInt(l.eval(s)) + asInt(r.eval(s));
            } else if (accept("-")) {
                Expr l = left;
                Expr r = term();
                left = s -> asInt(l.eval(s)) - asInt(r.eval(s));
            } else {
                return left;
            }
        }
    }

    private Expr term() {
        if (accept("-")) {
            Expr t = term();
            return s -> -asInt(t.eval(s));
        }
        if (accept("(")) {
            Expr e = expr();
            expect(")");
            return e;
        }
        String tok = next();
        if (isNumber(tok)) {
            Integer value = Integer.valueOf(tok);
            return s -> value;
        }
        if (isIdentifier(tok) && variables.contains(tok)) {
            String name = tok;
            return s -> {
                Object v = s.get(name);
                if (v == null) {
                    throw new IllegalStateException("variable " + name + " has no value");
                }
                return v;
            };
        }
        if (isIdentifier(tok) && elements.contains(tok)) {
            String element = tok;
            return s -> element;
        }
        throw new IllegalArgumentException("unknown identifier or unexpected token '" + tok + "'");
    }

    private static int asInt(Object o) {
        if (o instanceof Integer i) {
            return i;
        }
        throw new IllegalArgumentException("integer expected but got " + o);
    }
}