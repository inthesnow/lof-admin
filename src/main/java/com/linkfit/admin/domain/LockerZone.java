package com.linkfit.admin.domain;

public class LockerZone {
    private Long id;
    private Long gymId;
    private String name;
    private int rowsCount;
    private int colsCount;
    private int totalCount;
    private int displayOrder;

    /**
     * 번호 채번 축 — {@code ROW}=한 행을 끝까지 채우고 다음 행(가로),
     * {@code COL}=한 열을 위에서 아래로 채우고 다음 열(세로).
     */
    private String numberingAxis = "ROW";

    /**
     * 번호 진행 방향 — {@code LEFT}=왼쪽에서 시작, {@code RIGHT}=오른쪽에서 시작.
     */
    private String numberingDirection = "LEFT";

    public LockerZone() {}

    /**
     * 번호 {@code n}(1부터)이 놓일 격자 위치를 구한다.
     * 생성 시 채번과 화면 렌더링이 <b>반드시 같은 규칙</b>을 써야 번호와 실제 자리가 맞는다.
     * lockers.html의 동명 함수와 짝을 이룬다 — 한쪽만 고치면 배치가 어긋난다.
     */
    public static int[] positionOf(int n, int rows, int cols, String axis, String direction) {
        int idx = n - 1;
        int row, col;
        if ("COL".equals(axis)) {
            row = idx % rows;
            col = idx / rows;
        } else {
            row = idx / cols;
            col = idx % cols;
        }
        if ("RIGHT".equals(direction)) {
            col = cols - 1 - col;
        }
        return new int[]{row, col};
    }

    public int[] positionOf(int n) {
        return positionOf(n, rowsCount, colsCount, numberingAxis, numberingDirection);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getGymId() { return gymId; }
    public void setGymId(Long gymId) { this.gymId = gymId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getRowsCount() { return rowsCount; }
    public void setRowsCount(int rowsCount) { this.rowsCount = rowsCount; }
    public int getColsCount() { return colsCount; }
    public void setColsCount(int colsCount) { this.colsCount = colsCount; }
    public int getTotalCount() { return totalCount; }
    public void setTotalCount(int totalCount) { this.totalCount = totalCount; }
    public int getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
    public String getNumberingAxis() { return numberingAxis; }
    public void setNumberingAxis(String numberingAxis) { this.numberingAxis = numberingAxis; }
    public String getNumberingDirection() { return numberingDirection; }
    public void setNumberingDirection(String numberingDirection) { this.numberingDirection = numberingDirection; }
}
