-- ============================================================
-- 跃赛 · 体育赛事报名管理系统 数据库结构脚本
-- 库名：yuesai_sports（MySQL 8.0，utf8mb4）
-- 12 张表；active_flag STORED 生成列 + 唯一索引保证单活动赛事
-- ============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE DATABASE IF NOT EXISTS yuesai_sports DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE yuesai_sports;

-- 1. department 院系
CREATE TABLE IF NOT EXISTS department (
  id BIGINT NOT NULL AUTO_INCREMENT,
  code VARCHAR(30) NOT NULL COMMENT '院系编号，唯一',
  name VARCHAR(100) NOT NULL COMMENT '院系名称，唯一',
  enabled TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  create_time DATETIME NOT NULL,
  update_time DATETIME NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_department_code (code),
  UNIQUE KEY uk_department_name (name),
  CONSTRAINT ck_department_enabled CHECK (enabled IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='院系';

-- 2. sys_user 账号
CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT NOT NULL AUTO_INCREMENT,
  username VARCHAR(50) NOT NULL,
  password_hash VARCHAR(100) NOT NULL COMMENT 'BCrypt 哈希',
  real_name VARCHAR(50) NOT NULL,
  role VARCHAR(20) NOT NULL COMMENT 'ATHLETE/LEADER/ADMIN',
  student_no VARCHAR(30) NULL COMMENT '运动员必填且唯一',
  gender VARCHAR(10) NULL COMMENT 'MALE/FEMALE，运动员必填',
  department_id BIGINT NULL,
  phone VARCHAR(20) NULL,
  enabled TINYINT NOT NULL DEFAULT 1,
  auth_version INT NOT NULL DEFAULT 0 COMMENT '停用/改密/重置/角色院系变更同事务+1',
  create_time DATETIME NOT NULL,
  update_time DATETIME NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_user_username (username),
  UNIQUE KEY uk_sys_user_student_no (student_no),
  KEY idx_sys_user_dept_role (department_id, role),
  CONSTRAINT fk_user_dept FOREIGN KEY (department_id) REFERENCES department(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT ck_user_role CHECK (role IN ('ATHLETE','LEADER','ADMIN')),
  CONSTRAINT ck_user_gender CHECK (gender IS NULL OR gender IN ('MALE','FEMALE')),
  CONSTRAINT ck_user_enabled CHECK (enabled IN (0,1)),
  CONSTRAINT ck_user_auth_version CHECK (auth_version >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='账号';

-- 3. sports_meet 运动会（active_flag 生成列 + 唯一索引保证单活动赛事）
CREATE TABLE IF NOT EXISTS sports_meet (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  registration_start DATETIME NOT NULL,
  registration_end DATETIME NOT NULL COMMENT '报名截止，不含此时刻',
  competition_start DATE NOT NULL,
  competition_end DATE NOT NULL,
  max_events_per_athlete INT NOT NULL DEFAULT 2,
  points_rule JSON NOT NULL COMMENT '如 [9,7,6,5,4,3,2,1]',
  status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
  active_flag TINYINT GENERATED ALWAYS AS (
    CASE WHEN status IN ('REGISTRATION','CLOSED','RUNNING') THEN 1 ELSE NULL END
  ) STORED,
  schedule_status VARCHAR(20) NOT NULL DEFAULT 'NONE',
  schedule_version INT NOT NULL DEFAULT 0,
  create_time DATETIME NOT NULL,
  update_time DATETIME NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_sports_meet_active (active_flag),
  CONSTRAINT ck_meet_time CHECK (registration_start < registration_end),
  CONSTRAINT ck_meet_comp CHECK (competition_start <= competition_end),
  CONSTRAINT ck_meet_deadline CHECK (registration_end <= CAST(competition_start AS DATETIME)),
  CONSTRAINT ck_meet_status CHECK (status IN ('DRAFT','REGISTRATION','CLOSED','RUNNING','FINISHED')),
  CONSTRAINT ck_meet_schedule_status CHECK (schedule_status IN ('NONE','DRAFT','PUBLISHED')),
  CONSTRAINT ck_meet_max_events CHECK (max_events_per_athlete > 0),
  CONSTRAINT ck_meet_version CHECK (schedule_version >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='运动会';

-- 4. venue 场地
CREATE TABLE IF NOT EXISTS venue (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  type VARCHAR(20) NOT NULL COMMENT 'TRACK/FIELD',
  lane_count INT NULL COMMENT 'TRACK 必填正整数，FIELD 可空',
  location VARCHAR(200) NULL,
  enabled TINYINT NOT NULL DEFAULT 1,
  create_time DATETIME NOT NULL,
  update_time DATETIME NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_venue_name (name),
  CONSTRAINT ck_venue_type CHECK (type IN ('TRACK','FIELD')),
  CONSTRAINT ck_venue_lane CHECK (type = 'FIELD' OR lane_count IS NOT NULL),
  CONSTRAINT ck_venue_lane_pos CHECK (lane_count IS NULL OR lane_count > 0),
  CONSTRAINT ck_venue_enabled CHECK (enabled IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='场地';

-- 5. event 竞赛项目
CREATE TABLE IF NOT EXISTS event (
  id BIGINT NOT NULL AUTO_INCREMENT,
  meet_id BIGINT NOT NULL,
  name VARCHAR(100) NOT NULL,
  gender_group VARCHAR(10) NOT NULL,
  type VARCHAR(20) NOT NULL,
  total_limit INT NOT NULL,
  department_limit INT NOT NULL,
  group_capacity INT NOT NULL,
  expected_start DATETIME NOT NULL,
  expected_end DATETIME NOT NULL,
  score_unit VARCHAR(10) NOT NULL,
  ranking_direction VARCHAR(10) NOT NULL,
  record_value DECIMAL(12,3) NULL,
  record_note VARCHAR(200) NULL,
  result_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
  create_time DATETIME NOT NULL,
  update_time DATETIME NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_event_meet_name_gender (meet_id, name, gender_group),
  KEY idx_event_meet (meet_id),
  CONSTRAINT fk_event_meet FOREIGN KEY (meet_id) REFERENCES sports_meet(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT ck_event_gender CHECK (gender_group IN ('MALE','FEMALE')),
  CONSTRAINT ck_event_type CHECK (type IN ('TRACK','FIELD')),
  CONSTRAINT ck_event_limit CHECK (total_limit > 0 AND department_limit > 0 AND department_limit <= total_limit),
  CONSTRAINT ck_event_capacity CHECK (group_capacity > 0),
  CONSTRAINT ck_event_expected CHECK (expected_start < expected_end),
  CONSTRAINT ck_event_unit CHECK (score_unit IN ('SECOND','METER')),
  CONSTRAINT ck_event_direction CHECK (ranking_direction IN ('ASC','DESC')),
  CONSTRAINT ck_event_type_match CHECK (
    (type='TRACK' AND score_unit='SECOND' AND ranking_direction='ASC') OR
    (type='FIELD' AND score_unit='METER' AND ranking_direction='DESC')
  ),
  CONSTRAINT ck_event_result_status CHECK (result_status IN ('DRAFT','PUBLISHED','NOT_REQUIRED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='竞赛项目';

-- 6. event_slot 候选时段
CREATE TABLE IF NOT EXISTS event_slot (
  id BIGINT NOT NULL AUTO_INCREMENT,
  event_id BIGINT NOT NULL,
  venue_id BIGINT NOT NULL,
  start_time DATETIME NOT NULL,
  end_time DATETIME NOT NULL,
  sort_order INT NOT NULL DEFAULT 0,
  create_time DATETIME NOT NULL,
  update_time DATETIME NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_slot_event_venue_time (event_id, venue_id, start_time, end_time),
  KEY idx_slot_event_sort (event_id, sort_order),
  CONSTRAINT fk_slot_event FOREIGN KEY (event_id) REFERENCES event(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_slot_venue FOREIGN KEY (venue_id) REFERENCES venue(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT ck_slot_time CHECK (start_time < end_time),
  CONSTRAINT ck_slot_sort CHECK (sort_order >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='项目候选时段';

-- 7. registration 报名
CREATE TABLE IF NOT EXISTS registration (
  id BIGINT NOT NULL AUTO_INCREMENT,
  event_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  department_id BIGINT NOT NULL COMMENT '报名时所属院系快照',
  status VARCHAR(20) NOT NULL,
  leader_reviewer_id BIGINT NULL,
  leader_review_time DATETIME NULL,
  leader_opinion VARCHAR(500) NULL COMMENT '初审意见，驳回必填',
  admin_reviewer_id BIGINT NULL,
  admin_review_time DATETIME NULL,
  admin_opinion VARCHAR(500) NULL COMMENT '复核意见，驳回必填',
  submitted_at DATETIME NOT NULL,
  create_time DATETIME NOT NULL,
  update_time DATETIME NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_registration_event_user (event_id, user_id),
  KEY idx_reg_event_status (event_id, status),
  KEY idx_reg_event_dept_status (event_id, department_id, status),
  KEY idx_reg_user_status (user_id, status),
  CONSTRAINT fk_reg_event FOREIGN KEY (event_id) REFERENCES event(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_reg_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_reg_dept FOREIGN KEY (department_id) REFERENCES department(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_reg_leader FOREIGN KEY (leader_reviewer_id) REFERENCES sys_user(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_reg_admin FOREIGN KEY (admin_reviewer_id) REFERENCES sys_user(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT ck_reg_status CHECK (status IN ('PENDING_LEADER','PENDING_ADMIN','APPROVED','REJECTED','WITHDRAWN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='报名';

-- 8. schedule_group 分组
CREATE TABLE IF NOT EXISTS schedule_group (
  id BIGINT NOT NULL AUTO_INCREMENT,
  event_id BIGINT NOT NULL,
  group_no INT NOT NULL,
  slot_id BIGINT NULL COMMENT '未安排时为 NULL',
  unassigned_reason VARCHAR(300) NULL,
  create_time DATETIME NOT NULL,
  update_time DATETIME NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_group_event_no (event_id, group_no),
  UNIQUE KEY uk_group_slot (slot_id),
  KEY idx_group_event (event_id),
  CONSTRAINT fk_group_event FOREIGN KEY (event_id) REFERENCES event(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_group_slot FOREIGN KEY (slot_id) REFERENCES event_slot(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT ck_group_no CHECK (group_no > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='赛程分组';

-- 9. schedule_member 组内参赛者
CREATE TABLE IF NOT EXISTS schedule_member (
  id BIGINT NOT NULL AUTO_INCREMENT,
  group_id BIGINT NOT NULL,
  registration_id BIGINT NOT NULL,
  position_no INT NOT NULL COMMENT '径赛道次或田赛出场顺序，从 1 开始',
  create_time DATETIME NOT NULL,
  update_time DATETIME NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_member_registration (registration_id),
  UNIQUE KEY uk_member_group_position (group_id, position_no),
  KEY idx_member_group (group_id),
  CONSTRAINT fk_member_group FOREIGN KEY (group_id) REFERENCES schedule_group(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_member_reg FOREIGN KEY (registration_id) REFERENCES registration(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT ck_member_position CHECK (position_no > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='组内参赛者';

-- 10. result 成绩
CREATE TABLE IF NOT EXISTS result (
  id BIGINT NOT NULL AUTO_INCREMENT,
  registration_id BIGINT NOT NULL,
  status VARCHAR(20) NOT NULL,
  score DECIMAL(12,3) NULL COMMENT '正常必填且>0；异常必须 NULL',
  rank_no INT NULL COMMENT '发布时计算',
  points DECIMAL(12,4) NOT NULL DEFAULT 0 COMMENT '发布时计算，HALF_UP 4位',
  record_broken TINYINT NOT NULL DEFAULT 0,
  recorded_by BIGINT NOT NULL,
  recorded_at DATETIME NOT NULL,
  create_time DATETIME NOT NULL,
  update_time DATETIME NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_result_registration (registration_id),
  CONSTRAINT fk_result_reg FOREIGN KEY (registration_id) REFERENCES registration(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_result_user FOREIGN KEY (recorded_by) REFERENCES sys_user(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT ck_result_status CHECK (status IN ('NORMAL','DNS','FOUL')),
  CONSTRAINT ck_result_score CHECK (
    (status='NORMAL' AND score IS NOT NULL AND score > 0) OR
    (status IN ('DNS','FOUL') AND score IS NULL)
  ),
  CONSTRAINT ck_result_rank CHECK (rank_no IS NULL OR rank_no > 0),
  CONSTRAINT ck_result_points CHECK (points >= 0),
  CONSTRAINT ck_result_record CHECK (record_broken IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='成绩';

-- 11. announcement 公告
CREATE TABLE IF NOT EXISTS announcement (
  id BIGINT NOT NULL AUTO_INCREMENT,
  meet_id BIGINT NOT NULL,
  title VARCHAR(200) NOT NULL,
  content TEXT NOT NULL,
  status VARCHAR(20) NOT NULL,
  publisher_id BIGINT NOT NULL,
  published_at DATETIME NULL,
  create_time DATETIME NOT NULL,
  update_time DATETIME NOT NULL,
  PRIMARY KEY (id),
  KEY idx_ann_meet_status (meet_id, status),
  CONSTRAINT fk_ann_meet FOREIGN KEY (meet_id) REFERENCES sports_meet(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_ann_user FOREIGN KEY (publisher_id) REFERENCES sys_user(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT ck_ann_status CHECK (status IN ('DRAFT','PUBLISHED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='公告';

-- 12. operation_log 业务日志
CREATE TABLE IF NOT EXISTS operation_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  meet_id BIGINT NOT NULL,
  business_type VARCHAR(30) NOT NULL,
  business_id BIGINT NOT NULL COMMENT '多态引用，不建目标外键',
  action VARCHAR(40) NOT NULL,
  operator_id BIGINT NOT NULL,
  reason VARCHAR(500) NULL,
  before_data JSON NULL,
  after_data JSON NULL,
  create_time DATETIME NOT NULL,
  update_time DATETIME NOT NULL,
  PRIMARY KEY (id),
  KEY idx_log_biz (business_type, business_id, create_time),
  KEY idx_log_meet (meet_id, create_time),
  CONSTRAINT fk_log_meet FOREIGN KEY (meet_id) REFERENCES sports_meet(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_log_user FOREIGN KEY (operator_id) REFERENCES sys_user(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT ck_log_biz_type CHECK (business_type IN ('REGISTRATION','SCHEDULE','RESULT','EVENT')),
  CONSTRAINT ck_log_action CHECK (action IN ('SUBMIT','WITHDRAW','LEADER_APPROVE','LEADER_REJECT',
    'ADMIN_APPROVE','ADMIN_REJECT','GENERATE','UPDATE','PUBLISH','UNPUBLISH'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='业务操作日志';

SET FOREIGN_KEY_CHECKS = 1;
