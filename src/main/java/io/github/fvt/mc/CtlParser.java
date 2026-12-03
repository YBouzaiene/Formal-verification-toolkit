package io.github.fvt.mc;

/**
 * Parser for CTL formulas.
 * Grammar (lowest to highest precedence): implication (right associative, "->"), "|", "&",
 * unary: "!", EX, AX, EF, AF, EG, AG, E[f U g], A[f U g], "true", atoms, parentheses.
 */
public final class CtlParser {
    private final String text;
    private int pos;

    private CtlParser(String text) {
        this.text = text;
    }

    public static CtlFormula parse(String text) {
        if (text == null) {
            throw new IllegalArgumentException("formula must not be null");
        }
        CtlParser p = new CtlParser(text);
        CtlFormula f = p.implication();
        p.skip();
        if (p.pos != text.length()) {
            throw new IllegalArgumentException("unexpected input at position " + p.pos);
        }
        return f;
    }

    private CtlFormula implication() {
        CtlFormula left = disjunction();
        skip();
        if (text.startsWith("->", pos)) {
            pos += 2;
            return CtlFormula.implies(left, implication());
        }
        return left;
    }

    private CtlFormula disjunction() {
        CtlFormula left = conjunction();
        while (eat('|')) {
            left = CtlFormula.or(left, conjunction());
        }
        return left;
    }

    private CtlFormula conjunction() {
        CtlFormula left = unary();
        while (eat('&')) {
            left = CtlFormula.and(left, unary());
        }
        return left;
    }

    private CtlFormula unary() {
        if (eat('!')) {
            return CtlFormula.not(unary());
        }
        if (eat('(')) {
            CtlFormula inner = implication();
            expect(')');
            return inner;
        }
        String w = word();
        return switch (w) {
            case "true" -> CtlFormula.TRUE;
            case "EX" -> CtlFormula.ex(unary());
            case "AX" -> CtlFormula.ax(unary());
            case "EF" -> CtlFormula.ef(unary());
            case "AF" -> CtlFormula.af(unary());
            case "EG" -> CtlFormula.eg(unary());
            case "AG" -> CtlFormula.ag(unary());
            case "E" -> until(true);
            case "A" -> until(false);
            default -> CtlFormula.atom(w);
        };
    }

    private CtlFormula until(boolean existential) {
        expect('[');
        CtlFormula left = implication();
        String u = word();
        if (!"U".equals(u)) {
            throw new IllegalArgumentException("expected 'U' before position " + pos);
        }
        CtlFormula right = implication();
        expect(']');
        return existential ? CtlFormula.eu(left, right) : CtlFormula.au(left, right);
    }

    private String word() {
        skip();
        int start = pos;
        while (pos < text.length()
                && (Character.isLetterOrDigit(text.charAt(pos)) || text.charAt(pos) == '_')) {
            pos++;
        }
        if (start == pos) {
            throw new IllegalArgumentException("unexpected input at position " + pos);
        }
        return text.substring(start, pos);
    }

    private boolean eat(char c) {
        skip();
        if (pos < text.length() && text.charAt(pos) == c) {
            pos++;
            return true;
        }
        return false;
    }

    private void expect(char c) {
        if (!eat(c)) {
            throw new IllegalArgumentException("expected '" + c + "' at position " + pos);
        }
    }

    private void skip() {
        while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) {
            pos++;
        }
    }
}