package com.hospital.backend.controller;

import java.util.Map;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PingController {

	private final JdbcClient jdbcClient;

	public PingController(JdbcClient jdbcClient) {
		this.jdbcClient = jdbcClient;
	}

	@GetMapping("/api/ping")
	public Map<String, Object> ping() {
		try {
			Integer result = jdbcClient.sql("SELECT 1 FROM DUAL")
					.query(Integer.class)
					.single();
			return Map.of("status", "ok", "db", "connected", "select1", result);
		} catch (Exception e) {
			return Map.of(
					"status", "error",
					"db", "disconnected",
					"message", String.valueOf(e.getMessage()));
		}
	}
}
