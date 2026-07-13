package hr.telekom.wifi.web;

import hr.telekom.wifi.domain.WifiConfiguration;
import hr.telekom.wifi.service.WifiService;
import hr.telekom.wifi.web.dto.ErrorBody;
import hr.telekom.wifi.web.dto.WifiConfigurationDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API for WiFi parameters, implementing openapi/openapi.yaml. Acts as a
 * thin wrapper: DTO mapping + delegation to {@link WifiService}.
 */
@RestController
@Tag(name = "WiFi", description = "WiFi parameters of CPE devices")
public class WifiController {

    private final WifiService wifiService;
    private final WifiConfigurationMapper mapper;

    public WifiController(WifiService wifiService, WifiConfigurationMapper mapper) {
        this.wifiService = wifiService;
        this.mapper = mapper;
    }

    @GetMapping(value = "/wifi-parameter/{cpeId}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Fetch WiFi parameters for a CPE")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "WiFi configuration"),
            @ApiResponse(responseCode = "404", description = "Unknown cpeId",
                    content = @Content(schema = @Schema(implementation = ErrorBody.class))),
            @ApiResponse(responseCode = "502", description = "Platform communication error",
                    content = @Content(schema = @Schema(implementation = ErrorBody.class)))
    })
    public WifiConfigurationDto getWifiParameter(@PathVariable String cpeId) {
        WifiConfiguration config = wifiService.getWifiParameter(cpeId);
        return mapper.toDto(config);
    }

    @PutMapping(value = "/wifi-parameter",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Update WiFi parameters of a CPE")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Confirmed configuration"),
            @ApiResponse(responseCode = "400", description = "Invalid input",
                    content = @Content(schema = @Schema(implementation = ErrorBody.class))),
            @ApiResponse(responseCode = "404", description = "Unknown cpeId",
                    content = @Content(schema = @Schema(implementation = ErrorBody.class))),
            @ApiResponse(responseCode = "502", description = "Platform communication error",
                    content = @Content(schema = @Schema(implementation = ErrorBody.class)))
    })
    public WifiConfigurationDto putWifiParameter(@Valid @RequestBody WifiConfigurationDto request) {
        WifiConfiguration confirmed = wifiService.updateWifiParameter(mapper.toDomain(request));
        return mapper.toDto(confirmed);
    }
}
