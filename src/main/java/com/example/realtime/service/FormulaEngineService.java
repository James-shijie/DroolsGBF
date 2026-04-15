package com.example.realtime.service;

import com.example.realtime.engine.CompiledFormula;
import com.example.realtime.engine.FieldDictionary;
import com.example.realtime.engine.FormulaCompiler;
import com.example.realtime.model.FormulaDefinition;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.stereotype.Service;

@Service
public class FormulaEngineService {
    private final FormulaCompiler compiler;
    private final ObjectMapper objectMapper;
    private final FieldDictionary dictionary = new FieldDictionary();
    private final AtomicReference<List<CompiledFormula>> compiledRef = new AtomicReference<>(List.of());
    private final AtomicReference<List<FormulaDefinition>> definitionsRef = new AtomicReference<>(List.of());

    public FormulaEngineService(FormulaCompiler compiler, ObjectMapper objectMapper) {
        this.compiler = compiler;
        this.objectMapper = objectMapper;
    }

    public synchronized void replaceFormulas(List<FormulaDefinition> definitions) {
        List<CompiledFormula> compiled = new ArrayList<>(definitions.size());
        for (FormulaDefinition definition : definitions) {
            compiled.add(compiler.compile(definition, dictionary));
        }
        definitionsRef.set(List.copyOf(definitions));
        compiledRef.set(List.copyOf(compiled));
    }

    public List<FormulaDefinition> formulas() {
        return definitionsRef.get();
    }

    public synchronized void addFormula(FormulaDefinition definition) {
        List<FormulaDefinition> next = new ArrayList<>(definitionsRef.get());
        next.add(definition);
        replaceFormulas(next);
    }

    public Map<String, Double> processJson(long timestampMs, String jsonPayload) {
        try {
            Map<String, Number> map = objectMapper.readValue(jsonPayload, new TypeReference<>() {});
            return processValues(timestampMs, map);
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to parse JSON payload", e);
        }
    }

    public Map<String, Double> processValues(long timestampMs, Map<String, ? extends Number> values) {
        double[] indexed = new double[dictionary.size()];
        for (Map.Entry<String, ? extends Number> entry : values.entrySet()) {
            int idx = dictionary.getOrCreateIndex(entry.getKey());
            if (idx >= indexed.length) {
                double[] grown = new double[dictionary.size()];
                System.arraycopy(indexed, 0, grown, 0, indexed.length);
                indexed = grown;
            }
            indexed[idx] = entry.getValue().doubleValue();
        }

        Map<String, Double> result = new LinkedHashMap<>();
        for (CompiledFormula formula : compiledRef.get()) {
            formula.operator().onEvent(timestampMs, indexed);
            result.put(formula.name(), formula.operator().current());
        }
        return result;
    }
}
