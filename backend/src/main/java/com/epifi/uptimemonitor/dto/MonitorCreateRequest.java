package com.epifi.uptimemonitor.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class MonitorCreateRequest {

    @NotBlank(message = "url must not be blank")
    @Pattern(regexp = "^https?://.+", message = "url must start with http:// or https://")
    @Size(max = 2048, message = "url must be at most 2048 characters")
    private String url;

    @Size(max = 255, message = "name must be at most 255 characters")
    private String name;

    @Min(value = 10, message = "checkIntervalSeconds must be at least 10")
    @Max(value = 3600, message = "checkIntervalSeconds must be at most 3600")
    private Integer checkIntervalSeconds;

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getCheckIntervalSeconds() {
        return checkIntervalSeconds;
    }

    public void setCheckIntervalSeconds(Integer checkIntervalSeconds) {
        this.checkIntervalSeconds = checkIntervalSeconds;
    }
}
