package com.example.realtime.engine;

import com.example.realtime.model.FormulaDefinition;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FormulaCompilerTest {

    private final FormulaCompiler compiler = new FormulaCompiler();
    private final FieldDictionary dictionary = new FieldDictionary();

    @Test
    void compileSupportedFunctions() {
        CompiledFormula max = compiler.compile(new FormulaDefinition("1", "m", "max_all(A1)"), dictionary);
        CompiledFormula avg = compiler.compile(new FormulaDefinition("2", "a", "avg_win(A1, 100s)"), dictionary);
        CompiledFormula range = compiler.compile(new FormulaDefinition("3", "r", "range_win(A2, 500ms)"), dictionary);

        assertInstanceOf(MaxAllOperator.class, max.operator());
        assertInstanceOf(AvgWindowOperator.class, avg.operator());
        assertInstanceOf(RangeWindowOperator.class, range.operator());
    }

    @Test
    void rejectInvalidFunction() {
        assertThrows(IllegalArgumentException.class,
                () -> compiler.compile(new FormulaDefinition("x", "x", "foo(A1)"), dictionary));
    }
}
