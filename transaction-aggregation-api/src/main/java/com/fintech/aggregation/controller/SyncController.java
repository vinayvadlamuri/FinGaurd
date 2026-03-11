package com.fintech.aggregation.controller;

import com.fintech.aggregation.dto.SyncResult;
import com.fintech.aggregation.dto.SyncSummary;
import com.fintech.aggregation.model.enums.DataSource;
import com.fintech.aggregation.mocksource.BaseDataSource;
import com.fintech.aggregation.service.SyncService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/v1/sync")
@RequiredArgsConstructor @Tag(name = "Sync")
public class SyncController {
    private final SyncService syncService;
    private final List<BaseDataSource> dataSources;

    @PostMapping("/all")
    @Operation(summary = "Sync from all data sources")
    public SyncSummary syncAll() { return syncService.syncAll(); }

    @PostMapping("/{source}")
    @Operation(summary = "Sync from a specific data source")
    public ResponseEntity<SyncResult> syncOne(@PathVariable DataSource source) {
        return dataSources.stream().filter(ds -> ds.getSource() == source).findFirst()
            .map(ds -> ResponseEntity.ok(syncService.syncSource(ds)))
            .orElse(ResponseEntity.notFound().build());
    }
}
