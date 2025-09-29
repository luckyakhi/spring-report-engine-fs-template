package com.example.reporting.domain;

import java.util.List;

public record Binding(
        String type,           // singleCell | table
        String cell,           // for singleCell
        String area,           // for table anchor
        String dataset,        // dataset name for table
        List<Column> columns,
        String expr,           // for singleCell
        String format,
        String style
) {}
