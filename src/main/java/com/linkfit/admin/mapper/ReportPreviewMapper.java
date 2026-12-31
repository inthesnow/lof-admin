package com.linkfit.admin.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 분석 리포팅·TODO 시스템 미리보기 전용 매퍼 — <b>SELECT만</b> 한다.
 *
 * <p>개발 지시서(링크온핏 분석 리포팅·TODO 시스템) Batch 0 이후, 실제 구현에 착수하기 전에
 * "리포트가 어떤 모습으로 나오는지"를 눈으로 확인하기 위한 화면이 쓴다. 원천 테이블에 쓰기를
 * 하지 않고, {@code report_*} 테이블도 만들지 않으며, 이벤트 훅·스케줄러·푸시와도 무관하다.
 *
 * <p>{@code schema}는 조회할 DB 스키마 접두어다(예: {@code "linkfit_prod_check."}). 빈 문자열이면
 * 현재 접속 DB를 그대로 읽는다 — 운영 데이터로 전환할 때 설정값만 비우면 된다.
 * MyBatis {@code ${}}는 문자열 치환이라 SQL에 그대로 들어가므로, 호출부
 * ({@code ReportPreviewService})에서 반드시 형식 검증을 거친 설정값만 넘긴다.
 */
@Mapper
public interface ReportPreviewMapper {

    /** 조회 대상 지점 이름 — 어느 지점 데이터를 보고 있는지 화면에 표시하기 위함. */
    String findGymName(@Param("schema") String schema, @Param("gymId") Long gymId);

    /** 이번 달 1일~기준일 매출(환불 차감)과 지난달 같은 기간 합계 — 매출 관리(SaleMapper.revenueStats)와 같은 계산. */
    Map<String, Object> findMonthlyRevenue(@Param("schema") String schema, @Param("gymId") Long gymId,
                                           @Param("monthStart") java.time.LocalDate monthStart,
                                           @Param("baseDate") java.time.LocalDate baseDate,
                                           @Param("prevStart") java.time.LocalDate prevStart,
                                           @Param("prevEnd") java.time.LocalDate prevEnd);

    /**
     * 질문이 잦은 무료 회원(메인 사이트 개편 검토 1-11). 질문 = 회원이 트레이너 대화방(쪽지·기록)에 보낸
     * 메시지 — 앱의 피드백 요청 쪽지 포함, 원포인트 신청 대화방 제외. 무료 = tier가 비었거나 BASIC.
     */
    List<Map<String, Object>> findFrequentAskers(@Param("schema") String schema, @Param("gymId") Long gymId,
                                                 @Param("fromDate") java.time.LocalDate fromDate,
                                                 @Param("toDate") java.time.LocalDate toDate,
                                                 @Param("minQuestions") int minQuestions);

    /** 데이터 신선도(덤프 기준일 파악용) — 각 테이블의 최종 기록 시각. */
    Map<String, Object> findDataFreshness(@Param("schema") String schema);

    /** 지점 전체 요약 — 요약 카드. */
    Map<String, Object> findGymSummary(@Param("schema") String schema,
                                       @Param("gymId") Long gymId,
                                       @Param("baseDate") LocalDate baseDate,
                                       @Param("rangeStart") LocalDate rangeStart,
                                       @Param("rangeEnd") LocalDate rangeEnd);

    /**
     * 리포트 선택 메뉴에 쓸 트레이너 목록 — 집계 없이 id/이름/담당 인원만.
     *
     * <p>지점의 트레이너 판별은 {@code findTrainerSummary}와 똑같은 합집합({@code trainersInGym})을
     * 쓴다. 관리자 쪽 트레이너 드롭다운({@code /api/members/trainer-options})을 그대로 쓰지 않는
     * 이유는, 그쪽이 <b>현재 접속 DB</b>를 읽어서 미리보기가 보고 있는 스키마
     * ({@code report.preview.schema})와 트레이너 id 집합이 어긋날 수 있기 때문이다.
     */
    List<Map<String, Object>> findTrainerList(@Param("schema") String schema,
                                              @Param("gymId") Long gymId);

    /** 트레이너별 집계 — 담당 인원(이중 구조 양쪽), 만료 대상, 금일 대면, PT 보유자. */
    List<Map<String, Object>> findTrainerSummary(@Param("schema") String schema,
                                                 @Param("gymId") Long gymId,
                                                 @Param("baseDate") LocalDate baseDate,
                                                 @Param("rangeStart") LocalDate rangeStart,
                                                 @Param("rangeEnd") LocalDate rangeEnd);

    /** 회원권 만료 대상자 — 재등록자(동일 type의 이후 시작 건 보유)는 제외. PT는 대상 아님. */
    List<Map<String, Object>> findExpiringMembers(@Param("schema") String schema,
                                                  @Param("gymId") Long gymId,
                                                  @Param("baseDate") LocalDate baseDate,
                                                  @Param("rangeStart") LocalDate rangeStart,
                                                  @Param("rangeEnd") LocalDate rangeEnd);

    /** PT 잔여 보유자 + 최근 3개월 사용 횟수 — 소진 예상 계산 입력값. */
    List<Map<String, Object>> findPtDepletion(@Param("schema") String schema,
                                              @Param("gymId") Long gymId,
                                              @Param("baseDate") LocalDate baseDate);

    /** 기준일의 대면 예정자(트레이너 일정) — PT / 원포인트. OT는 스케줄 유형에 존재하지 않는다. */
    List<Map<String, Object>> findScheduledLessons(@Param("schema") String schema,
                                                   @Param("gymId") Long gymId,
                                                   @Param("baseDate") LocalDate baseDate);

    /** 담당 트레이너 미배정 회원 — 두 경로(trainer_members / user_profiles.trainer_id) 모두 없음. */
    List<Map<String, Object>> findUnassignedMembers(@Param("schema") String schema,
                                                    @Param("gymId") Long gymId);

    /** 기준일에 홀딩(정지) 중인 회원. */
    List<Map<String, Object>> findHoldMembers(@Param("schema") String schema,
                                              @Param("gymId") Long gymId,
                                              @Param("baseDate") LocalDate baseDate);

    /** 담당 지정 이중 구조 드리프트 — 두 경로의 배정이 서로 어긋난 건수. */
    Map<String, Object> findAssignmentDrift(@Param("schema") String schema,
                                            @Param("gymId") Long gymId);
}
