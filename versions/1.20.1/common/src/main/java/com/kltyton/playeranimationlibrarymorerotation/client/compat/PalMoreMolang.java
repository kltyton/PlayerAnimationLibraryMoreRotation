package com.kltyton.playeranimationlibrarymorerotation.client.compat;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Lightweight, zero-dependency Bedrock Molang expression evaluator for Minecraft 1.20.1 (P03 / C13).
 *
 * <p>Follows Bedrock / Mocha semantics: {@code query.anim_time} / {@code q.anim_time} is in seconds,
 * trigonometric functions ({@code math.sin}, {@code math.cos}, {@code math.tan}) accept degrees,
 * and inverse trigonometric functions return degrees.</p>
 */
public final class PalMoreMolang {
    private PalMoreMolang() {
    }

    @FunctionalInterface
    public interface Expr {
        float eval(float animTimeSeconds);
    }

    public static @Nullable Expr compile(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            Parser parser = new Parser(raw.trim());
            Expr expr = parser.parseTernary();
            parser.skipWhitespace();
            return parser.isAtEnd() ? expr : null;
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static final class Parser {
        private final String src;
        private int pos;

        Parser(String src) {
            this.src = src;
        }

        boolean isAtEnd() {
            return this.pos >= this.src.length();
        }

        void skipWhitespace() {
            while (this.pos < this.src.length() && Character.isWhitespace(this.src.charAt(this.pos))) {
                this.pos++;
            }
        }

        private char peek() {
            return this.pos < this.src.length() ? this.src.charAt(this.pos) : '\0';
        }

        private boolean match(String token) {
            skipWhitespace();
            if (this.src.startsWith(token, this.pos)) {
                this.pos += token.length();
                return true;
            }
            return false;
        }

        Expr parseTernary() {
            Expr cond = parseComparison();
            if (match("?")) {
                Expr whenTrue = parseTernary();
                if (!match(":")) {
                    throw new IllegalArgumentException("Expected ':' in ternary");
                }
                Expr whenFalse = parseTernary();
                return t -> cond.eval(t) != 0.0F ? whenTrue.eval(t) : whenFalse.eval(t);
            }
            return cond;
        }

        private Expr parseComparison() {
            Expr left = parseAdditive();
            while (true) {
                if (match("<=")) {
                    Expr l = left;
                    Expr r = parseAdditive();
                    left = t -> l.eval(t) <= r.eval(t) ? 1.0F : 0.0F;
                } else if (match(">=")) {
                    Expr l = left;
                    Expr r = parseAdditive();
                    left = t -> l.eval(t) >= r.eval(t) ? 1.0F : 0.0F;
                } else if (match("==")) {
                    Expr l = left;
                    Expr r = parseAdditive();
                    left = t -> Math.abs(l.eval(t) - r.eval(t)) <= 1.0E-5F ? 1.0F : 0.0F;
                } else if (match("!=")) {
                    Expr l = left;
                    Expr r = parseAdditive();
                    left = t -> Math.abs(l.eval(t) - r.eval(t)) > 1.0E-5F ? 1.0F : 0.0F;
                } else if (match("<")) {
                    Expr l = left;
                    Expr r = parseAdditive();
                    left = t -> l.eval(t) < r.eval(t) ? 1.0F : 0.0F;
                } else if (match(">")) {
                    Expr l = left;
                    Expr r = parseAdditive();
                    left = t -> l.eval(t) > r.eval(t) ? 1.0F : 0.0F;
                } else {
                    break;
                }
            }
            return left;
        }

        private Expr parseAdditive() {
            Expr left = parseMultiplicative();
            while (true) {
                if (match("+")) {
                    Expr l = left;
                    Expr r = parseMultiplicative();
                    left = t -> l.eval(t) + r.eval(t);
                } else if (match("-")) {
                    Expr l = left;
                    Expr r = parseMultiplicative();
                    left = t -> l.eval(t) - r.eval(t);
                } else {
                    break;
                }
            }
            return left;
        }

        private Expr parseMultiplicative() {
            Expr left = parseUnary();
            while (true) {
                if (match("*")) {
                    Expr l = left;
                    Expr r = parseUnary();
                    left = t -> l.eval(t) * r.eval(t);
                } else if (match("/")) {
                    Expr l = left;
                    Expr r = parseUnary();
                    left = t -> {
                        float denom = r.eval(t);
                        return Math.abs(denom) <= 1.0E-7F ? 0.0F : l.eval(t) / denom;
                    };
                } else {
                    break;
                }
            }
            return left;
        }

        private Expr parseUnary() {
            if (match("+")) {
                return parseUnary();
            }
            if (match("-")) {
                Expr inner = parseUnary();
                return t -> -inner.eval(t);
            }
            if (match("!")) {
                Expr inner = parseUnary();
                return t -> inner.eval(t) == 0.0F ? 1.0F : 0.0F;
            }
            return parsePrimary();
        }

        private Expr parsePrimary() {
            skipWhitespace();
            if (match("(")) {
                Expr inner = parseTernary();
                if (!match(")")) {
                    throw new IllegalArgumentException("Unclosed '('");
                }
                return inner;
            }

            char c = peek();
            if ((c >= '0' && c <= '9') || c == '.') {
                return parseNumber();
            }
            if (Character.isLetter(c) || c == '_') {
                return parseIdentifierOrCall();
            }
            throw new IllegalArgumentException("Unexpected char '" + c + "' at " + this.pos);
        }

        private Expr parseNumber() {
            int start = this.pos;
            while (this.pos < this.src.length()) {
                char c = this.src.charAt(this.pos);
                if ((c >= '0' && c <= '9') || c == '.') {
                    this.pos++;
                } else if ((c == 'e' || c == 'E') && this.pos > start) {
                    this.pos++;
                    if (this.pos < this.src.length() && (this.src.charAt(this.pos) == '+' || this.src.charAt(this.pos) == '-')) {
                        this.pos++;
                    }
                } else {
                    break;
                }
            }
            float val = Float.parseFloat(this.src.substring(start, this.pos));
            return t -> val;
        }

        private Expr parseIdentifierOrCall() {
            int start = this.pos;
            while (this.pos < this.src.length()) {
                char c = this.src.charAt(this.pos);
                if (Character.isLetterOrDigit(c) || c == '_' || c == '.') {
                    this.pos++;
                } else {
                    break;
                }
            }
            String ident = this.src.substring(start, this.pos).toLowerCase(Locale.ROOT);
            if (match("(")) {
                List<Expr> args = new ArrayList<>();
                skipWhitespace();
                if (!match(")")) {
                    do {
                        args.add(parseTernary());
                    } while (match(","));
                    if (!match(")")) {
                        throw new IllegalArgumentException("Expected ')' after arguments for " + ident);
                    }
                }
                return resolveFunction(ident, args);
            }
            return resolveIdentifier(ident);
        }

        private Expr resolveIdentifier(String ident) {
            return switch (ident) {
                case "query.anim_time", "q.anim_time", "query.life_time", "q.life_time" -> t -> t;
                case "math.pi", "pi" -> t -> (float) Math.PI;
                case "true" -> t -> 1.0F;
                case "false" -> t -> 0.0F;
                default -> t -> 0.0F;
            };
        }

        private Expr resolveFunction(String name, List<Expr> args) {
            return switch (name) {
                case "math.sin" -> unary(args, x -> (float) Math.sin(Math.toRadians(x)));
                case "math.cos" -> unary(args, x -> (float) Math.cos(Math.toRadians(x)));
                case "math.tan" -> unary(args, x -> (float) Math.tan(Math.toRadians(x)));
                case "math.asin" -> unary(args, x -> (float) Math.toDegrees(Math.asin(Math.max(-1.0F, Math.min(1.0F, x)))));
                case "math.acos" -> unary(args, x -> (float) Math.toDegrees(Math.acos(Math.max(-1.0F, Math.min(1.0F, x)))));
                case "math.atan" -> unary(args, x -> (float) Math.toDegrees(Math.atan(x)));
                case "math.abs" -> unary(args, Math::abs);
                case "math.floor" -> unary(args, x -> (float) Math.floor(x));
                case "math.ceil" -> unary(args, x -> (float) Math.ceil(x));
                case "math.round" -> unary(args, x -> (float) Math.round(x));
                case "math.sqrt" -> unary(args, x -> (float) Math.sqrt(Math.max(0.0F, x)));
                case "math.exp" -> unary(args, x -> (float) Math.exp(x));
                case "math.ln" -> unary(args, x -> x > 0.0F ? (float) Math.log(x) : 0.0F);
                case "math.hermite_blend" -> unary(args, x -> {
                    float c = Math.max(0.0F, Math.min(1.0F, x));
                    return 3.0F * c * c - 2.0F * c * c * c;
                });
                case "math.min" -> binary(args, Math::min);
                case "math.max" -> binary(args, Math::max);
                case "math.pow" -> binary(args, (a, b) -> (float) Math.pow(a, b));
                case "math.mod" -> binary(args, (a, b) -> Math.abs(b) <= 1.0E-7F ? 0.0F : a % b);
                case "math.atan2" -> binary(args, (y, x) -> (float) Math.toDegrees(Math.atan2(y, x)));
                case "math.clamp" -> ternary(args, (v, lo, hi) -> Math.max(lo, Math.min(hi, v)));
                case "math.lerp" -> ternary(args, (a, b, alpha) -> a + (b - a) * alpha);
                default -> throw new IllegalArgumentException("Unsupported Molang function: " + name);
            };
        }

        private static Expr unary(List<Expr> args, FloatUnaryOp op) {
            if (args.size() != 1) throw new IllegalArgumentException("Expected 1 arg");
            Expr a = args.get(0);
            return t -> op.apply(a.eval(t));
        }

        private static Expr binary(List<Expr> args, FloatBinaryOp op) {
            if (args.size() != 2) throw new IllegalArgumentException("Expected 2 args");
            Expr a = args.get(0);
            Expr b = args.get(1);
            return t -> op.apply(a.eval(t), b.eval(t));
        }

        private static Expr ternary(List<Expr> args, FloatTernaryOp op) {
            if (args.size() != 3) throw new IllegalArgumentException("Expected 3 args");
            Expr a = args.get(0);
            Expr b = args.get(1);
            Expr c = args.get(2);
            return t -> op.apply(a.eval(t), b.eval(t), c.eval(t));
        }
    }

    @FunctionalInterface
    private interface FloatUnaryOp {
        float apply(float x);
    }

    @FunctionalInterface
    private interface FloatBinaryOp {
        float apply(float a, float b);
    }

    @FunctionalInterface
    private interface FloatTernaryOp {
        float apply(float a, float b, float c);
    }
}
