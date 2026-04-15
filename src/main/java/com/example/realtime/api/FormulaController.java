package com.example.realtime.api;

import com.example.realtime.model.FormulaDefinition;
import com.example.realtime.service.FormulaEngineService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class FormulaController {
    private final FormulaEngineService service;

    public FormulaController(FormulaEngineService service) {
        this.service = service;
    }

    @GetMapping("/formulas")
    public List<FormulaRequest> formulas() {
        return service.formulas().stream()
                .map(f -> new FormulaRequest(f.id(), f.name(), f.expr()))
                .collect(Collectors.toList());
    }

    @PostMapping("/formulas")
    public void replaceFormulas(@Valid @RequestBody List<FormulaRequest> formulas) {
        List<FormulaDefinition> definitions = formulas.stream()
                .map(this::toDefinition)
                .toList();
        service.replaceFormulas(definitions);
    }

    @PostMapping("/formula")
    public void addFormula(@Valid @RequestBody FormulaRequest formula) {
        service.addFormula(toDefinition(formula));
    }

    @PostMapping("/events")
    public Map<String, Double> process(@Valid @RequestBody EventRequest request) {
        long ts = request.timestampMs() > 0 ? request.timestampMs() : System.currentTimeMillis();
        return service.processValues(ts, request.values());
    }

    private FormulaDefinition toDefinition(FormulaRequest req) {
        return new FormulaDefinition(req.id(), req.name(), req.expr());
    }
}
