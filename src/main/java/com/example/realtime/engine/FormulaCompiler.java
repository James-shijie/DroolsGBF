package com.example.realtime.engine;

import com.example.realtime.model.FormulaDefinition;
import java.time.Duration;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class FormulaCompiler {
    private static final Pattern EXPR_PATTERN = Pattern.compile("\\s*([a-zA-Z_][a-zA-Z0-9_]*)\\s*\\((.*)\\)\\s*");

    public CompiledFormula compile(FormulaDefinition definition, FieldDictionary dictionary) {
        Matcher matcher = EXPR_PATTERN.matcher(definition.expr());
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Invalid expression: " + definition.expr());
        }

        String function = matcher.group(1).toLowerCase(Locale.ROOT);
        String[] args = matcher.group(2).split(",");
        return switch (function) {
            case "max_all" -> compileMaxAll(definition, dictionary, args);
            case "avg_win" -> compileAvgWin(definition, dictionary, args);
            case "range_win" -> compileRangeWin(definition, dictionary, args);
            default -> throw new IllegalArgumentException("Unsupported function: " + function);
        };
    }

    private CompiledFormula compileMaxAll(FormulaDefinition definition, FieldDictionary dictionary, String[] args) {
        if (args.length != 1) {
            throw new IllegalArgumentException("max_all requires 1 argument");
        }
        int idx = dictionary.getOrCreateIndex(args[0].trim());
        return new CompiledFormula(definition.id(), definition.name(), new MaxAllOperator(idx));
    }

    private CompiledFormula compileAvgWin(FormulaDefinition definition, FieldDictionary dictionary, String[] args) {
        if (args.length != 2) {
            throw new IllegalArgumentException("avg_win requires 2 arguments");
        }
        int idx = dictionary.getOrCreateIndex(args[0].trim());
        long windowMs = parseDurationMs(args[1].trim());
        return new CompiledFormula(definition.id(), definition.name(), new AvgWindowOperator(idx, windowMs));
    }

    private CompiledFormula compileRangeWin(FormulaDefinition definition, FieldDictionary dictionary, String[] args) {
        if (args.length != 2) {
            throw new IllegalArgumentException("range_win requires 2 arguments");
        }
        int idx = dictionary.getOrCreateIndex(args[0].trim());
        long windowMs = parseDurationMs(args[1].trim());
        return new CompiledFormula(definition.id(), definition.name(), new RangeWindowOperator(idx, windowMs));
    }

    private long parseDurationMs(String token) {
        String normalized = token.toLowerCase(Locale.ROOT);
        if (normalized.endsWith("ms")) {
            return Long.parseLong(normalized.substring(0, normalized.length() - 2));
        }
        if (normalized.endsWith("s")) {
            long seconds = Long.parseLong(normalized.substring(0, normalized.length() - 1));
            return Duration.ofSeconds(seconds).toMillis();
        }
        throw new IllegalArgumentException("Unsupported duration token: " + token);
    }
}
