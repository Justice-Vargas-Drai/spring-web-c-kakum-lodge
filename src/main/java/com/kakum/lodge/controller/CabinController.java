package com.kakum.lodge.controller;

import com.kakum.lodge.dto.CabinRequest;
import com.kakum.lodge.dto.CabinResponse;
import com.kakum.lodge.service.CabinService;
import com.kakum.lodge.web.GlobalExceptionHandler.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/cabins")
@Tag(name = "Cabins", description = "The lodge's cabins, managed by the front desk")
public class CabinController {

    private final CabinService service;

    public CabinController(CabinService service) { this.service = service; }

    @GetMapping
    @Operation(summary = "List the cabins")
    @ApiResponse(responseCode = "200", description = "All cabins, by id")
    public List<CabinResponse> list() { return service.list(); }

    @GetMapping("/{id}")
    @Operation(summary = "Fetch one cabin")
    @ApiResponse(responseCode = "200", description = "The cabin")
    @ApiResponse(responseCode = "404", description = "Cabin not found",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public CabinResponse get(@PathVariable Long id) { return service.get(id); }

    @PostMapping
    @Operation(summary = "Add a cabin")
    @ApiResponse(responseCode = "201", description = "Cabin added",
            headers = @Header(name = "Location", description = "Where the new cabin can be read",
                    schema = @Schema(type = "string")))
    @ApiResponse(responseCode = "400", description = "Invalid fields (see fields)",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<CabinResponse> create(@Valid @RequestBody CabinRequest request) {
        CabinResponse created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Change a cabin")
    @ApiResponse(responseCode = "200", description = "The changed cabin")
    @ApiResponse(responseCode = "400", description = "Invalid fields (see fields)",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Cabin not found",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public CabinResponse update(@PathVariable Long id, @Valid @RequestBody CabinRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Remove a cabin")
    @ApiResponse(responseCode = "204", description = "Cabin removed")
    @ApiResponse(responseCode = "404", description = "Cabin not found",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
