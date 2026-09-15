package com.mdl.moto_data_logging.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MotoDataLoggingController {

    @GetMapping("/")
    public String hello() {
        return "this is the initial moto data logging test";
    }
}
