-- 개발 DB(linkfit)에 빠져 있던 운영 테이블 2종 생성 (2026-12-20)
--
-- ⚠️ 실행 대상은 로컬 개발 스키마 `linkfit`. 운영 DB에는 이미 둘 다 존재한다.
--    docs/sql/local/ 아래 = 상위 폴더의 "남아있으면 운영 미적용" 규칙 대상이 아님.
--
-- 배경: 운영 덤프와 로컬을 전수 대조하다 발견. 두 테이블 모두 운영에는 있고
--       lof-backend 코드가 실제로 읽고 쓰는데 로컬에만 없었다 — 즉 아래 기능은
--       로컬에서 "Table doesn't exist"로 깨져 있었다.
--         iap_purchases : IapPurchaseMapper.xml (인앱결제 구매 기록 조회/저장/상태변경)
--         post_images   : PostMapper.java       (게시글 이미지 조회/저장)
--       운영에 있고 로컬에 없는 나머지(members, message, message_recipient,
--       exercises_backup_*, crm_feedback_tickets_orphan_backup_*)는 전수 grep 결과
--       코드가 테이블로 참조하지 않는 레거시/백업이라 대상에서 제외했다.
--
-- 정의는 운영(linkfit_prod_check)의 SHOW CREATE TABLE 그대로다. 재실행 안전.

CREATE TABLE IF NOT EXISTS `iap_purchases` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `user_id` varchar(50) NOT NULL,
  `product_id` varchar(100) NOT NULL COMMENT '스토어 상품 ID',
  `platform` enum('ios','android') NOT NULL,
  `purchase_token` varchar(1000) NOT NULL COMMENT 'Android: purchase_token / iOS: transaction_id',
  `transaction_id` varchar(200) DEFAULT NULL COMMENT '스토어 트랜잭션 ID',
  `status` enum('granted','failed','refunded') NOT NULL DEFAULT 'granted',
  `expires_at` timestamp NULL DEFAULT NULL COMMENT '구독 만료일 (구독 상품만)',
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_purchase_token` (`purchase_token`(500)),
  KEY `idx_iap_user_id` (`user_id`),
  KEY `idx_iap_transaction_id` (`transaction_id`),
  CONSTRAINT `iap_purchases_ibfk_1` FOREIGN KEY (`user_id`)
    REFERENCES `users` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `post_images` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT,
  `post_id` bigint(20) unsigned NOT NULL,
  `image_url` varchar(500) NOT NULL,
  `s3_key` varchar(500) NOT NULL,
  `sort_order` int(11) NOT NULL DEFAULT 0,
  `created_at` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`id`),
  KEY `idx_post_images_post_id` (`post_id`),
  CONSTRAINT `post_images_ibfk_1` FOREIGN KEY (`post_id`)
    REFERENCES `posts` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SELECT TABLE_NAME, TABLE_ROWS FROM information_schema.TABLES
 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME IN ('iap_purchases','post_images');
