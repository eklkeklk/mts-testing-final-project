package ru.mts.itmo.finalwork;

public record Order(String id, String owner, String title, int quantity, int totalRub, String status) { }
