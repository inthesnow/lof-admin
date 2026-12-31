package com.linkfit.admin.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/// lof-backend가 소유한 push_outbox(휴대폰 푸시 대기열)에 줄만 넣는다. 실제 발송은 lof-backend가 한다 —
/// lof-admin에는 Firebase 키가 없다(docs: lof-backend docs/sql/PROD_DEPLOY_20261231_push.sql).
@Mapper
public interface PushOutboxMapper {

    @Insert("""
            <script>
            INSERT INTO push_outbox (user_id, title, body, type, ref_id) VALUES
            <foreach collection="userIds" item="u" separator=",">
              (#{u}, #{title}, #{body}, #{type}, #{refId})
            </foreach>
            </script>
            """)
    int enqueueMany(@Param("userIds") List<String> userIds, @Param("title") String title,
                    @Param("body") String body, @Param("type") String type, @Param("refId") String refId);

    @Select("SELECT name FROM gym WHERE id = #{gymId}")
    String findGymName(@Param("gymId") Long gymId);
}
