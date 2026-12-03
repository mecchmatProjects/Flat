package com.planner.optimization;

import java.util.List;

public record ValidationResult(boolean valid, List<String> violations) {}