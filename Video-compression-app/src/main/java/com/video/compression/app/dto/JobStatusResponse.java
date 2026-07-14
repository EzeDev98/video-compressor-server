package com.video.compression.app.dto;

import com.video.compression.app.enums.ResponseStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class JobStatusResponse {
    private ResponseStatus status;
    private String message;
}