package com.linkfit.admin.service;

import com.linkfit.admin.domain.LockerZone;
import com.linkfit.admin.domain.Membership;

import java.util.List;
import java.util.Map;

public interface LockerService {
    List<LockerZone> listZones(Long gymId);
    /**
     * 라커 구역 생성. 번호는 1..totalCount로 자동 부여되며, 그 번호가 격자의 어느 칸에
     * 해당하는지는 {@code numberingAxis}/{@code numberingDirection}이 결정한다
     * (화면 렌더링도 같은 규칙을 쓴다 — {@link LockerZone#positionOf(int)}).
     * 두 값은 생성 시점에만 정해진다 — 나중에 바꾸면 이미 배정된 라커의 번호와
     * 실물 위치가 어긋나므로 수정 경로를 두지 않는다.
     */
    LockerZone createZone(Long gymId, String name, int rowsCount, int colsCount, int totalCount,
                           String numberingAxis, String numberingDirection);
    void updateZone(Long zoneId, Long gymId, String name, int rowsCount, int colsCount, int totalCount);
    void deleteZone(Long zoneId, Long gymId);
    Map<String, Object> listLockers(Long zoneId, Long gymId);
    void assign(Long lockerId, Long gymId, Membership membership);
    List<Map<String, Object>> listAvailable(Long gymId);
}
