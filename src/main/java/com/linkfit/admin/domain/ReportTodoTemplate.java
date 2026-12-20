package com.linkfit.admin.domain;

import java.time.LocalDateTime;

/**
 * 리포팅 에이전트 — 지점이 직접 정한 매일 반복 TODO 항목({@code report_todo_templates}).
 *
 * <p>{@code enabled}가 켜진 항목만 매일 모든 트레이너의 TODO 목록에 자동으로 들어간다.
 * 날짜별 생성/완료 상태는 저장하지 않는다 — 목록은 조회 시점에 계산된다.
 */
public class ReportTodoTemplate {

    private Long id;
    private Long gymId;
    private String title;
    private boolean enabled;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getGymId() { return gymId; }
    public void setGymId(Long gymId) { this.gymId = gymId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
