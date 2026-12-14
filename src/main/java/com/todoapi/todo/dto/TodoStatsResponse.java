package com.todoapi.todo.dto;

public record TodoStatsResponse(long total, long completed, long pending, double completionRate) {

    public static TodoStatsResponse of(long total, long completed) {
        double completionRate = total == 0 ? 0.0 : Math.round(completed * 100.0 / total) / 100.0;
        return new TodoStatsResponse(total, completed, total - completed, completionRate);
    }
}
