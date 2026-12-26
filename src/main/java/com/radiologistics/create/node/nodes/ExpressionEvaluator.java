package com.radiologistics.create.node.nodes;

import java.util.*;

public class ExpressionEvaluator {

    public static boolean isTruthy(Object obj) {
        if (obj == null) return false;
        if (obj instanceof Boolean b) return b;
        if (obj instanceof Number n) return n.doubleValue() != 0.0;
        if (obj instanceof String s) {
            String trimmed = s.trim();
            if (trimmed.isEmpty() || trimmed.equalsIgnoreCase("false") || trimmed.equals("0") || trimmed.equals("0.0")) {
                return false;
            }
            return true;
        }
        return true;
    }

    public static double toDouble(Object obj) {
        if (obj == null) return 0.0;
        if (obj instanceof Number n) return n.doubleValue();
        if (obj instanceof Boolean b) return b ? 1.0 : 0.0;
        try {
            return Double.parseDouble(String.valueOf(obj).trim());
        } catch (Exception e) {
            return 0.0;
        }
    }

    public static String formatValue(Object obj) {
        if (obj == null) return "";
        if (obj instanceof Double d) {
            if (d == Math.floor(d) && !Double.isInfinite(d) && !Double.isNaN(d)) {
                return String.valueOf(d.longValue());
            }
            return String.valueOf(d);
        }
        if (obj instanceof Float f) {
            if (f == Math.floor(f) && !Float.isInfinite(f) && !Float.isNaN(f)) {
                return String.valueOf(f.longValue());
            }
            return String.valueOf(f);
        }
        return String.valueOf(obj);
    }

    public static boolean areEqual(Object a, Object b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        if (isNumeric(a) && isNumeric(b)) {
            return Math.abs(toDouble(a) - toDouble(b)) < 1e-9;
        }
        if (a instanceof Boolean || b instanceof Boolean ||
            formatValue(a).equalsIgnoreCase("true") || formatValue(a).equalsIgnoreCase("false") ||
            formatValue(b).equalsIgnoreCase("true") || formatValue(b).equalsIgnoreCase("false")) {
            if ((formatValue(a).equalsIgnoreCase("true") || formatValue(a).equalsIgnoreCase("false")) &&
                (formatValue(b).equalsIgnoreCase("true") || formatValue(b).equalsIgnoreCase("false"))) {
                return formatValue(a).equalsIgnoreCase(formatValue(b));
            }
        }
        return formatValue(a).equals(formatValue(b));
    }

    private static boolean isNumeric(Object obj) {
        if (obj instanceof Number) return true;
        if (obj == null) return false;
        try {
            Double.parseDouble(String.valueOf(obj).trim());
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static Object evaluate(String expression, Map<String, Object> variables) {
        if (expression == null || expression.trim().isEmpty()) {
            return 0.0;
        }
        try {
            return new Parser(expression, variables != null ? variables : Collections.emptyMap()).parse();
        } catch (Exception e) {
            return 0.0;
        }
    }

    private static class Parser {
        private final String str;
        private final Map<String, Object> variables;
        private int pos = -1;
        private int ch;

        public Parser(String str, Map<String, Object> variables) {
            this.str = str;
            this.variables = variables;
        }

        private void nextChar() {
            ch = (++pos < str.length()) ? str.charAt(pos) : -1;
        }

        private boolean eat(int charToEat) {
            while (ch == ' ') nextChar();
            if (ch == charToEat) {
                nextChar();
                return true;
            }
            return false;
        }

        private boolean eatStr(String s) {
            while (ch == ' ') nextChar();
            if (pos < 0 || pos >= str.length()) return false;
            int len = s.length();
            if (pos + len <= str.length() && str.substring(pos, pos + len).equals(s)) {
                for (int i = 0; i < len; i++) nextChar();
                return true;
            }
            return false;
        }

        public Object parse() {
            nextChar();
            Object x = parseLogicalOr();
            while (ch == ' ') nextChar();
            if (pos < str.length()) throw new RuntimeException("Unexpected character: " + (char) ch);
            return x;
        }

        private Object parseLogicalOr() {
            Object x = parseLogicalAnd();
            for (;;) {
                if (eatStr("||")) {
                    Object right = parseLogicalAnd();
                    x = (isTruthy(x) || isTruthy(right)) ? 1.0 : 0.0;
                } else return x;
            }
        }

        private Object parseLogicalAnd() {
            Object x = parseEquality();
            for (;;) {
                if (eatStr("&&")) {
                    Object right = parseEquality();
                    x = (isTruthy(x) && isTruthy(right)) ? 1.0 : 0.0;
                } else return x;
            }
        }

        private Object parseEquality() {
            Object x = parseRelational();
            for (;;) {
                if (eatStr("==")) {
                    x = areEqual(x, parseRelational()) ? 1.0 : 0.0;
                } else if (eatStr("!=")) {
                    x = !areEqual(x, parseRelational()) ? 1.0 : 0.0;
                } else return x;
            }
        }

        private Object parseRelational() {
            Object x = parseExpression();
            for (;;) {
                if (eatStr("<=")) {
                    x = (toDouble(x) <= toDouble(parseExpression())) ? 1.0 : 0.0;
                } else if (eatStr(">=")) {
                    x = (toDouble(x) >= toDouble(parseExpression())) ? 1.0 : 0.0;
                } else if (eatStr("<")) {
                    x = (toDouble(x) < toDouble(parseExpression())) ? 1.0 : 0.0;
                } else if (eatStr(">")) {
                    x = (toDouble(x) > toDouble(parseExpression())) ? 1.0 : 0.0;
                } else return x;
            }
        }

        private Object parseExpression() {
            Object x = parseTerm();
            for (;;) {
                if (eat('+')) {
                    Object right = parseTerm();
                    if (x instanceof String || right instanceof String) {
                        x = formatValue(x) + formatValue(right);
                    } else {
                        x = toDouble(x) + toDouble(right);
                    }
                } else if (eat('-')) {
                    x = toDouble(x) - toDouble(parseTerm());
                } else return x;
            }
        }

        private Object parseTerm() {
            Object x = parseFactor();
            for (;;) {
                if (eat('*')) {
                    x = toDouble(x) * toDouble(parseFactor());
                } else if (eat('/')) {
                    double div = toDouble(parseFactor());
                    x = (div == 0.0) ? 0.0 : toDouble(x) / div;
                } else if (eat('%')) {
                    double mod = toDouble(parseFactor());
                    x = (mod == 0.0) ? 0.0 : toDouble(x) % mod;
                } else return x;
            }
        }

        private Object parseFactor() {
            while (ch == ' ') nextChar();
            if (eat('+')) return toDouble(parseFactor());
            if (eat('-')) return -toDouble(parseFactor());
            if (eat('!')) return isTruthy(parseFactor()) ? 0.0 : 1.0;

            Object x;
            int startPos = this.pos;
            if (eat('(')) {
                x = parseLogicalOr();
                eat(')');
            } else if (ch == '"' || ch == '\'') {
                int quote = ch;
                nextChar();
                StringBuilder sb = new StringBuilder();
                while (ch != -1 && ch != quote) {
                    if (ch == '\\') {
                        nextChar();
                        if (ch == 'n') sb.append('\n');
                        else if (ch == 't') sb.append('\t');
                        else if (ch == 'r') sb.append('\r');
                        else if (ch == '\\') sb.append('\\');
                        else if (ch == '"') sb.append('"');
                        else if (ch == '\'') sb.append('\'');
                        else if (ch != -1) sb.append((char) ch);
                    } else {
                        sb.append((char) ch);
                    }
                    nextChar();
                }
                if (ch == quote) nextChar();
                x = sb.toString();
            } else if ((ch >= '0' && ch <= '9') || ch == '.') {
                while ((ch >= '0' && ch <= '9') || ch == '.') nextChar();
                try {
                    x = Double.parseDouble(str.substring(startPos, this.pos));
                } catch (NumberFormatException e) {
                    x = 0.0;
                }
            } else if ((ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z') || ch == '_') {
                while ((ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z') || (ch >= '0' && ch <= '9') || ch == '_') nextChar();
                String name = str.substring(startPos, this.pos);
                if (eat('(')) {
                    List<Object> args = new ArrayList<>();
                    if (!eat(')')) {
                        args.add(parseLogicalOr());
                        while (eat(',')) {
                            args.add(parseLogicalOr());
                        }
                        eat(')');
                    }
                    x = evalFunc(name, args);
                } else {
                    if (name.equalsIgnoreCase("true")) {
                        x = 1.0;
                    } else if (name.equalsIgnoreCase("false")) {
                        x = 0.0;
                    } else if (name.equalsIgnoreCase("null")) {
                        x = "";
                    } else {
                        x = variables.getOrDefault(name, 0.0);
                    }
                }
            } else {
                throw new RuntimeException("Unexpected: " + (char) ch);
            }

            if (eat('^')) {
                x = Math.pow(toDouble(x), toDouble(parseFactor()));
            }

            return x;
        }

        private Object evalFunc(String name, List<Object> args) {
            Object first = args.isEmpty() ? 0.0 : args.get(0);
            double firstNum = toDouble(first);
            return switch (name.toLowerCase(Locale.ROOT)) {
                case "sin" -> Math.sin(firstNum);
                case "cos" -> Math.cos(firstNum);
                case "tan" -> Math.tan(firstNum);
                case "asin" -> Math.asin(Math.max(-1.0, Math.min(1.0, firstNum)));
                case "acos" -> Math.acos(Math.max(-1.0, Math.min(1.0, firstNum)));
                case "atan" -> Math.atan(firstNum);
                case "atan2" -> {
                    double yVal = firstNum;
                    double xVal = args.size() > 1 ? toDouble(args.get(1)) : 0.0;
                    if (Math.abs(yVal) < 1e-12 && Math.abs(xVal) < 1e-12) {
                        yield 0.0;
                    }
                    yield Math.atan2(yVal, xVal);
                }
                case "hypot" -> Math.hypot(firstNum, args.size() > 1 ? toDouble(args.get(1)) : 0.0);
                case "sign" -> Math.signum(firstNum);
                case "wrap" -> com.radiologistics.create.node.AngleMath.wrap180(firstNum);
                case "clamp" -> {
                    double lo = args.size() > 1 ? toDouble(args.get(1)) : firstNum;
                    double hi = args.size() > 2 ? toDouble(args.get(2)) : firstNum;
                    yield Math.max(Math.min(lo, hi), Math.min(Math.max(lo, hi), firstNum));
                }
                case "sqrt" -> Math.sqrt(firstNum);
                case "abs" -> Math.abs(firstNum);
                case "rad" -> Math.toRadians(firstNum);
                case "deg" -> Math.toDegrees(firstNum);
                case "floor" -> Math.floor(firstNum);
                case "ceil" -> Math.ceil(firstNum);
                case "round" -> (double) Math.round(firstNum);
                case "pow" -> Math.pow(firstNum, args.size() > 1 ? toDouble(args.get(1)) : 0.0);
                case "min" -> Math.min(firstNum, args.size() > 1 ? toDouble(args.get(1)) : 0.0);
                case "max" -> Math.max(firstNum, args.size() > 1 ? toDouble(args.get(1)) : 0.0);
                case "str" -> formatValue(first);
                case "len" -> (double) formatValue(first).length();
                case "num" -> toDouble(first);
                case "upper" -> formatValue(first).toUpperCase(Locale.ROOT);
                case "lower" -> formatValue(first).toLowerCase(Locale.ROOT);
                case "trim" -> formatValue(first).trim();
                case "contains" -> {
                    String part = args.size() > 1 ? formatValue(args.get(1)).toLowerCase(Locale.ROOT) : "";
                    yield formatValue(first).toLowerCase(Locale.ROOT).contains(part) ? 1.0 : 0.0;
                }
                case "part" -> {
                    String separator = args.size() > 1 ? formatValue(args.get(1)) : ",";
                    String[] parts = separator.isEmpty() ? new String[]{formatValue(first)}
                            : formatValue(first).split(java.util.regex.Pattern.quote(separator), -1);
                    int index = args.size() > 2 ? (int) toDouble(args.get(2)) : 0;
                    yield index >= 0 && index < parts.length ? parts[index].trim() : "";
                }
                case "replace" -> {
                    String from = args.size() > 1 ? formatValue(args.get(1)) : "";
                    String to = args.size() > 2 ? formatValue(args.get(2)) : "";
                    yield from.isEmpty() ? formatValue(first) : formatValue(first).replace(from, to);
                }
                case "fixed" -> {
                    int digits = (int) Math.max(0, Math.min(6, args.size() > 1 ? toDouble(args.get(1)) : 0));
                    yield String.format(Locale.US, "%." + digits + "f", firstNum);
                }
                default -> 0.0;
            };
        }
    }
}
