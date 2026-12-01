-- ============================================================
-- 跃赛 · 演示数据脚本（seed）——已按架构文档修订版 §3.4/§3.5 口径生成
-- 口径：4 院系 / 37 账号（1 管理员 + 4 领队 + 32 运动员）/ 2 届赛事
--       男子100米 13 人审核通过（编排演示 8+5 两组：6 CS + 5 ME + 2 ART）
--       历史届男子100米 8 人预置成绩：并列第 2 各 6.5 分、破纪录、持平纪录、DNS、FOUL
--       团体积分合计：CS 15.5 / ME 8.5 / ART 8 / ECON 5 = 37 分（与原型四院口径一致）
-- 说明：第 1 届为 FINISHED 归档快照，直接写入已发布 result 驱动积分看板，不重演编排流程。
--       全部账号初始密码 123456（BCrypt 哈希常量已校验，Spring Security 兼容 $2b$）。
--       学号规则：2027 + 院序号2位 + 院内序号3位（CS 2027001001..008 等）。
-- ============================================================

USE yuesai_sports;
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- 清空演示数据（重复导入时幂等）
TRUNCATE TABLE operation_log;
TRUNCATE TABLE announcement;
TRUNCATE TABLE result;
TRUNCATE TABLE schedule_member;
TRUNCATE TABLE schedule_group;
TRUNCATE TABLE registration;
TRUNCATE TABLE event_slot;
TRUNCATE TABLE event;
TRUNCATE TABLE venue;
TRUNCATE TABLE sports_meet;
TRUNCATE TABLE sys_user;
TRUNCATE TABLE department;

-- ---------- 1. 院系（4 个，权威口径：第 4 院为「经济学院」） ----------
INSERT INTO department (id, code, name, enabled, create_time, update_time) VALUES
 (1, 'CS',   '计算机学院', 1, NOW(), NOW()),
 (2, 'ME',   '机械学院',   1, NOW(), NOW()),
 (3, 'ART',  '艺术学院',   1, NOW(), NOW()),
 (4, 'ECON', '经济学院',   1, NOW(), NOW());

-- ---------- 2. 账号（37 个，统一密码 123456，直接写死 BCrypt 哈希常量） ----------
-- 管理员：院系为 NULL（前端显示「—」）
INSERT INTO sys_user (id, username, password_hash, real_name, role, student_no, gender, department_id, phone, enabled, auth_version, create_time, update_time) VALUES
 (1, 'admin', '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '系统管理员', 'ADMIN', NULL, NULL, NULL, '13800000000', 1, 0, NOW(), NOW());
-- 领队：每院 1 名，共 4 名
INSERT INTO sys_user (id, username, password_hash, real_name, role, student_no, gender, department_id, phone, enabled, auth_version, create_time, update_time) VALUES
 (2, 'leader_cs',   '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '李明', 'LEADER', NULL, NULL, 1, '13800000001', 1, 0, NOW(), NOW()),
 (3, 'leader_me',   '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '张伟', 'LEADER', NULL, NULL, 2, '13800000002', 1, 0, NOW(), NOW()),
 (4, 'leader_art',  '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '陈静', 'LEADER', NULL, NULL, 3, '13800000003', 1, 0, NOW(), NOW()),
 (5, 'leader_econ', '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '赵敏', 'LEADER', NULL, NULL, 4, '13800000004', 1, 0, NOW(), NOW());

-- 运动员 32 名：每院 8 人（男 6 女 2），学号 2027+院序号2位+院内序号3位
-- id 由显式指定：CS=10..17（男10-15/女16-17）、ME=18..25（男18-23/女24-25）、
--               ART=26..33（男26-31/女32-33）、ECON=34..41（男34-39/女40-41）
-- 张晨 = athlete_cs01 / 2027001001 / 计算机学院 / 男（报名演示主账号）
INSERT INTO sys_user (id, username, password_hash, real_name, role, student_no, gender, department_id, phone, enabled, auth_version, create_time, update_time) VALUES
 (10, 'athlete_cs01',   '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '张晨', 'ATHLETE', '2027001001', 'MALE',   1, '13900000001', 1, 0, NOW(), NOW()),
 (11, 'athlete_cs02',   '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '李强', 'ATHLETE', '2027001002', 'MALE',   1, '13900000002', 1, 0, NOW(), NOW()),
 (12, 'athlete_cs03',   '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '赵磊', 'ATHLETE', '2027001003', 'MALE',   1, '13900000003', 1, 0, NOW(), NOW()),
 (13, 'athlete_cs04',   '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '孙鹏', 'ATHLETE', '2027001004', 'MALE',   1, '13900000004', 1, 0, NOW(), NOW()),
 (14, 'athlete_cs05',   '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '王浩', 'ATHLETE', '2027001005', 'MALE',   1, '13900000005', 1, 0, NOW(), NOW()),
 (15, 'athlete_cs06',   '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '周斌', 'ATHLETE', '2027001006', 'MALE',   1, '13900000006', 1, 0, NOW(), NOW()),
 (16, 'athlete_cs07',   '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '何静', 'ATHLETE', '2027001007', 'FEMALE', 1, '13900000007', 1, 0, NOW(), NOW()),
 (17, 'athlete_cs08',   '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '宋丽', 'ATHLETE', '2027001008', 'FEMALE', 1, '13900000008', 1, 0, NOW(), NOW()),
 (18, 'athlete_me01',   '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '王涛', 'ATHLETE', '2027002001', 'MALE',   2, '13900000011', 1, 0, NOW(), NOW()),
 (19, 'athlete_me02',   '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '刘洋', 'ATHLETE', '2027002002', 'MALE',   2, '13900000012', 1, 0, NOW(), NOW()),
 (20, 'athlete_me03',   '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '陈超', 'ATHLETE', '2027002003', 'MALE',   2, '13900000013', 1, 0, NOW(), NOW()),
 (21, 'athlete_me04',   '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '杨帆', 'ATHLETE', '2027002004', 'MALE',   2, '13900000014', 1, 0, NOW(), NOW()),
 (22, 'athlete_me05',   '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '黄磊', 'ATHLETE', '2027002005', 'MALE',   2, '13900000015', 1, 0, NOW(), NOW()),
 (23, 'athlete_me06',   '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '徐明', 'ATHLETE', '2027002006', 'MALE',   2, '13900000016', 1, 0, NOW(), NOW()),
 (24, 'athlete_me07',   '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '刘婷', 'ATHLETE', '2027002007', 'FEMALE', 2, '13900000017', 1, 0, NOW(), NOW()),
 (25, 'athlete_me08',   '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '郭雪', 'ATHLETE', '2027002008', 'FEMALE', 2, '13900000018', 1, 0, NOW(), NOW()),
 (26, 'athlete_art01',  '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '周杰', 'ATHLETE', '2027003001', 'MALE',   3, '13900000021', 1, 0, NOW(), NOW()),
 (27, 'athlete_art02',  '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '吴涛', 'ATHLETE', '2027003002', 'MALE',   3, '13900000022', 1, 0, NOW(), NOW()),
 (28, 'athlete_art03',  '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '郑凯', 'ATHLETE', '2027003003', 'MALE',   3, '13900000023', 1, 0, NOW(), NOW()),
 (29, 'athlete_art04',  '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '冯刚', 'ATHLETE', '2027003004', 'MALE',   3, '13900000024', 1, 0, NOW(), NOW()),
 (30, 'athlete_art05',  '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '许强', 'ATHLETE', '2027003005', 'MALE',   3, '13900000025', 1, 0, NOW(), NOW()),
 (31, 'athlete_art06',  '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '韩磊', 'ATHLETE', '2027003006', 'MALE',   3, '13900000026', 1, 0, NOW(), NOW()),
 (32, 'athlete_art07',  '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '林芳', 'ATHLETE', '2027003007', 'FEMALE', 3, '13900000027', 1, 0, NOW(), NOW()),
 (33, 'athlete_art08',  '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '高敏', 'ATHLETE', '2027003008', 'FEMALE', 3, '13900000028', 1, 0, NOW(), NOW()),
 (34, 'athlete_econ01', '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '朱军', 'ATHLETE', '2027004001', 'MALE',   4, '13900000031', 1, 0, NOW(), NOW()),
 (35, 'athlete_econ02', '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '程亮', 'ATHLETE', '2027004002', 'MALE',   4, '13900000032', 1, 0, NOW(), NOW()),
 (36, 'athlete_econ03', '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '苏鹏', 'ATHLETE', '2027004003', 'MALE',   4, '13900000033', 1, 0, NOW(), NOW()),
 (37, 'athlete_econ04', '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '梁波', 'ATHLETE', '2027004004', 'MALE',   4, '13900000034', 1, 0, NOW(), NOW()),
 (38, 'athlete_econ05', '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '唐磊', 'ATHLETE', '2027004005', 'MALE',   4, '13900000035', 1, 0, NOW(), NOW()),
 (39, 'athlete_econ06', '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '冯凯', 'ATHLETE', '2027004006', 'MALE',   4, '13900000036', 1, 0, NOW(), NOW()),
 (40, 'athlete_econ07', '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '赵雪', 'ATHLETE', '2027004007', 'FEMALE', 4, '13900000037', 1, 0, NOW(), NOW()),
 (41, 'athlete_econ08', '$2b$10$j0Wn/WXAgVHvcgMdl/9wuOKEOM6.1g/hCWleaOqdP5i8KLZez.S3W', '孙玉', 'ATHLETE', '2027004008', 'FEMALE', 4, '13900000038', 1, 0, NOW(), NOW());

-- ---------- 3. 届次（id=1 归档 FINISHED；id=2 主演示届次 REGISTRATION，active_flag 自动生成 1） ----------
INSERT INTO sports_meet (id, name, registration_start, registration_end, competition_start, competition_end,
  max_events_per_athlete, points_rule, status, schedule_status, schedule_version, create_time, update_time) VALUES
 (1, '2026年校园秋季运动会', '2026-09-01 00:00:00', '2026-09-20 23:59:59', '2026-10-16', '2026-10-17',
  2, '[9,7,6,5,4,3,2,1]', 'FINISHED', 'PUBLISHED', 1, NOW(), NOW()),
 (2, '2027年校园春季运动会', '2027-03-20 00:00:00', '2027-04-10 23:59:59', '2027-04-15', '2027-04-16',
  2, '[9,7,6,5,4,3,2,1]', 'REGISTRATION', 'NONE', 0, NOW(), NOW());

-- ---------- 4. 场地 ----------
INSERT INTO venue (id, name, type, lane_count, location, enabled, create_time, update_time) VALUES
 (1, '一号塑胶跑道', 'TRACK', 8, '田径场主跑道', 1, NOW(), NOW()),
 (2, '跳远沙坑',     'FIELD', NULL, '田径场东侧', 1, NOW(), NOW()),
 (3, '二号跑道',     'TRACK', 6, '田径场副跑道（维护中）', 0, NOW(), NOW());

-- ---------- 5. 项目（101-104 属第 2 届主演示届；105 属第 1 届归档快照） ----------
INSERT INTO event (id, meet_id, name, gender_group, type, total_limit, department_limit, group_capacity,
  expected_start, expected_end, score_unit, ranking_direction, record_value, record_note, result_status, create_time, update_time) VALUES
 (101, 2, '100米', 'MALE',   'TRACK', 20, 8, 8, '2027-04-15 08:00:00', '2027-04-15 09:00:00', 'SECOND', 'ASC',  12.500, '2026年校运会纪录', 'DRAFT', NOW(), NOW()),
 (102, 2, '100米', 'FEMALE', 'TRACK', 12, 6, 6, '2027-04-15 09:00:00', '2027-04-15 10:00:00', 'SECOND', 'ASC',  13.800, '2026年校运会纪录', 'DRAFT', NOW(), NOW()),
 (103, 2, '200米', 'MALE',   'TRACK', 12, 6, 6, '2027-04-15 08:30:00', '2027-04-15 10:00:00', 'SECOND', 'ASC',  25.600, '2026年校运会纪录', 'DRAFT', NOW(), NOW()),
 (104, 2, '跳远',  'MALE',   'FIELD', 12, 6, 6, '2027-04-15 10:00:00', '2027-04-15 11:30:00', 'METER',  'DESC', 6.500,  '2026年校运会纪录', 'DRAFT', NOW(), NOW()),
 (105, 1, '100米', 'MALE',   'TRACK', 20, 8, 8, '2026-10-16 08:00:00', '2026-10-16 09:00:00', 'SECOND', 'ASC',  12.500, '2025年校运会纪录', 'PUBLISHED', NOW(), NOW());

-- ---------- 6. 候选时段（103 与 101 时段重叠：兼项冲突演示；归档时段用于历史赛程展示） ----------
INSERT INTO event_slot (id, event_id, venue_id, start_time, end_time, sort_order, create_time, update_time) VALUES
 (1, 101, 1, '2027-04-15 08:00:00', '2027-04-15 08:20:00', 0, NOW(), NOW()),
 (2, 101, 1, '2027-04-15 08:20:00', '2027-04-15 08:40:00', 1, NOW(), NOW()),
 (3, 101, 1, '2027-04-15 08:40:00', '2027-04-15 09:00:00', 2, NOW(), NOW()),
 (4, 103, 1, '2027-04-15 08:30:00', '2027-04-15 08:50:00', 0, NOW(), NOW()),
 (5, 104, 2, '2027-04-15 10:00:00', '2027-04-15 10:45:00', 0, NOW(), NOW()),
 (6, 104, 2, '2027-04-15 10:45:00', '2027-04-15 11:30:00', 1, NOW(), NOW()),
 (7, 105, 1, '2026-10-16 08:00:00', '2026-10-16 08:20:00', 0, NOW(), NOW()),
 (8, 105, 1, '2026-10-16 08:20:00', '2026-10-16 08:40:00', 1, NOW(), NOW());

-- ---------- 7. 归档届次（第 1 届）男子100米报名快照：10 人全部 APPROVED ----------
-- 分布：CS 张晨(10)/李强(11)/赵磊(12)；ME 王涛(18)/刘洋(19)；ART 周杰(26)/吴涛(27)；ECON 朱军(34)/程亮(35)；另 DNS/FOUL 各 1 人
INSERT INTO registration (id, event_id, user_id, department_id, status, leader_reviewer_id, leader_review_time, leader_opinion,
  admin_reviewer_id, admin_review_time, admin_opinion, submitted_at, create_time, update_time) VALUES
 (2001, 105, 10, 1, 'APPROVED', 2, '2026-09-06 09:00:00', '同意参赛', 1, '2026-09-07 10:00:00', '复核通过', '2026-09-05 09:00:00', NOW(), NOW()),
 (2002, 105, 11, 1, 'APPROVED', 2, '2026-09-06 09:00:00', '同意参赛', 1, '2026-09-07 10:00:00', '复核通过', '2026-09-05 09:00:00', NOW(), NOW()),
 (2003, 105, 18, 2, 'APPROVED', 3, '2026-09-06 09:00:00', '同意参赛', 1, '2026-09-07 10:00:00', '复核通过', '2026-09-05 09:00:00', NOW(), NOW()),
 (2004, 105, 26, 3, 'APPROVED', 4, '2026-09-06 09:00:00', '同意参赛', 1, '2026-09-07 10:00:00', '复核通过', '2026-09-05 09:00:00', NOW(), NOW()),
 (2005, 105, 34, 4, 'APPROVED', 5, '2026-09-06 09:00:00', '同意参赛', 1, '2026-09-07 10:00:00', '复核通过', '2026-09-05 09:00:00', NOW(), NOW()),
 (2006, 105, 27, 3, 'APPROVED', 4, '2026-09-06 09:00:00', '同意参赛', 1, '2026-09-07 10:00:00', '复核通过', '2026-09-05 09:00:00', NOW(), NOW()),
 (2007, 105, 19, 2, 'APPROVED', 3, '2026-09-06 09:00:00', '同意参赛', 1, '2026-09-07 10:00:00', '复核通过', '2026-09-05 09:00:00', NOW(), NOW()),
 (2008, 105, 35, 4, 'APPROVED', 5, '2026-09-06 09:00:00', '同意参赛', 1, '2026-09-07 10:00:00', '复核通过', '2026-09-05 09:00:00', NOW(), NOW()),
 (2009, 105, 12, 1, 'APPROVED', 2, '2026-09-06 09:00:00', '同意参赛', 1, '2026-09-07 10:00:00', '复核通过', '2026-09-05 09:00:00', NOW(), NOW()),
 (2010, 105, 20, 2, 'APPROVED', 3, '2026-09-06 09:00:00', '同意参赛', 1, '2026-09-07 10:00:00', '复核通过', '2026-09-05 09:00:00', NOW(), NOW());

-- ---------- 8. 归档届次（第 1 届）男子100米历史成绩快照（37 分四院分布） ----------
-- 张晨 12.100 破纪录(基准12.500) 夺 9 分；李强/王涛 12.300 并列第 2 各 6.5 分（(7+6)/2）；
-- 周杰 12.500 持平历史基准（严格优于才标记，不置 record_broken）第 4 得 5 分；
-- 朱军 12.600 第 5；吴涛 12.700 第 6；刘洋 12.800 第 7；程亮 12.900 第 8；赵磊 DNS、陈超 FOUL（名次空、积分 0）。
-- 合计：CS 9+6.5=15.5、ME 6.5+2=8.5、ART 5+3=8、ECON 4+1=5，总计 37 分。
INSERT INTO result (id, registration_id, status, score, rank_no, points, record_broken, recorded_by, recorded_at, create_time, update_time) VALUES
 (1, 2001, 'NORMAL', 12.100, 1,    9.0000, 1, 1, '2026-10-16 12:00:00', NOW(), NOW()),
 (2, 2002, 'NORMAL', 12.300, 2,    6.5000, 0, 1, '2026-10-16 12:00:00', NOW(), NOW()),
 (3, 2003, 'NORMAL', 12.300, 2,    6.5000, 0, 1, '2026-10-16 12:00:00', NOW(), NOW()),
 (4, 2004, 'NORMAL', 12.500, 4,    5.0000, 0, 1, '2026-10-16 12:00:00', NOW(), NOW()),
 (5, 2005, 'NORMAL', 12.600, 5,    4.0000, 0, 1, '2026-10-16 12:00:00', NOW(), NOW()),
 (6, 2006, 'NORMAL', 12.700, 6,    3.0000, 0, 1, '2026-10-16 12:00:00', NOW(), NOW()),
 (7, 2007, 'NORMAL', 12.800, 7,    2.0000, 0, 1, '2026-10-16 12:00:00', NOW(), NOW()),
 (8, 2008, 'NORMAL', 12.900, 8,    1.0000, 0, 1, '2026-10-16 12:00:00', NOW(), NOW()),
 (9, 2009, 'DNS',    NULL,   NULL, 0.0000, 0, 1, '2026-10-16 12:00:00', NOW(), NOW()),
 (10, 2010, 'FOUL',  NULL,   NULL, 0.0000, 0, 1, '2026-10-16 12:00:00', NOW(), NOW());

-- ---------- 9. 归档届次（第 1 届）赛程快照（已发布：10 人分 8+2 两组） ----------
INSERT INTO schedule_group (id, event_id, group_no, slot_id, unassigned_reason, create_time, update_time) VALUES
 (501, 105, 1, 7, NULL, NOW(), NOW()),
 (502, 105, 2, 8, NULL, NOW(), NOW());

INSERT INTO schedule_member (id, group_id, registration_id, position_no, create_time, update_time) VALUES
 (601, 501, 2001, 1, NOW(), NOW()),
 (602, 501, 2002, 2, NOW(), NOW()),
 (603, 501, 2003, 3, NOW(), NOW()),
 (604, 501, 2004, 4, NOW(), NOW()),
 (605, 501, 2005, 5, NOW(), NOW()),
 (606, 501, 2006, 6, NOW(), NOW()),
 (607, 501, 2007, 7, NOW(), NOW()),
 (608, 501, 2008, 8, NOW(), NOW()),
 (609, 502, 2009, 1, NOW(), NOW()),
 (610, 502, 2010, 2, NOW(), NOW());

-- ---------- 10. 主演示届次（第 2 届）报名分布 ----------
-- 项目 101（男子100米）：13 条 APPROVED（6 CS + 5 ME + 2 ART，编排演示 8+5 两组）
--   + 1 PENDING_LEADER + 1 PENDING_ADMIN + 1 REJECTED（含驳回原因）+ 1 WITHDRAWN
-- 项目 103（男子200米）：4 条 APPROVED（张晨/李强/王涛/周杰同时已报 101，用于兼项冲突演示）
-- 项目 102（女子100米）：6 条 APPROVED；项目 104（男子跳远）：5 条 APPROVED
INSERT INTO registration (id, event_id, user_id, department_id, status, leader_reviewer_id, leader_review_time, leader_opinion,
  admin_reviewer_id, admin_review_time, admin_opinion, submitted_at, create_time, update_time) VALUES
 (3001, 101, 10, 1, 'APPROVED', 2, '2027-03-26 09:00:00', '同意参赛', 1, '2027-03-27 10:00:00', '复核通过', '2027-03-25 10:00:00', NOW(), NOW()),
 (3002, 101, 11, 1, 'APPROVED', 2, '2027-03-26 09:00:00', '同意参赛', 1, '2027-03-27 10:00:00', '复核通过', '2027-03-25 10:00:00', NOW(), NOW()),
 (3003, 101, 12, 1, 'APPROVED', 2, '2027-03-26 09:00:00', '同意参赛', 1, '2027-03-27 10:00:00', '复核通过', '2027-03-25 10:00:00', NOW(), NOW()),
 (3004, 101, 13, 1, 'APPROVED', 2, '2027-03-26 09:00:00', '同意参赛', 1, '2027-03-27 10:00:00', '复核通过', '2027-03-25 10:00:00', NOW(), NOW()),
 (3005, 101, 14, 1, 'APPROVED', 2, '2027-03-26 09:00:00', '同意参赛', 1, '2027-03-27 10:00:00', '复核通过', '2027-03-25 10:00:00', NOW(), NOW()),
 (3006, 101, 15, 1, 'APPROVED', 2, '2027-03-26 09:00:00', '同意参赛', 1, '2027-03-27 10:00:00', '复核通过', '2027-03-25 10:00:00', NOW(), NOW()),
 (3007, 101, 18, 2, 'APPROVED', 3, '2027-03-26 09:00:00', '同意参赛', 1, '2027-03-27 10:00:00', '复核通过', '2027-03-25 10:00:00', NOW(), NOW()),
 (3008, 101, 19, 2, 'APPROVED', 3, '2027-03-26 09:00:00', '同意参赛', 1, '2027-03-27 10:00:00', '复核通过', '2027-03-25 10:00:00', NOW(), NOW()),
 (3009, 101, 20, 2, 'APPROVED', 3, '2027-03-26 09:00:00', '同意参赛', 1, '2027-03-27 10:00:00', '复核通过', '2027-03-25 10:00:00', NOW(), NOW()),
 (3010, 101, 21, 2, 'APPROVED', 3, '2027-03-26 09:00:00', '同意参赛', 1, '2027-03-27 10:00:00', '复核通过', '2027-03-25 10:00:00', NOW(), NOW()),
 (3011, 101, 22, 2, 'APPROVED', 3, '2027-03-26 09:00:00', '同意参赛', 1, '2027-03-27 10:00:00', '复核通过', '2027-03-25 10:00:00', NOW(), NOW()),
 (3012, 101, 26, 3, 'APPROVED', 4, '2027-03-26 09:00:00', '同意参赛', 1, '2027-03-27 10:00:00', '复核通过', '2027-03-25 10:00:00', NOW(), NOW()),
 (3013, 101, 27, 3, 'APPROVED', 4, '2027-03-26 09:00:00', '同意参赛', 1, '2027-03-27 10:00:00', '复核通过', '2027-03-25 10:00:00', NOW(), NOW()),
 (3014, 101, 23, 2, 'PENDING_LEADER', NULL, NULL, NULL, NULL, NULL, NULL, '2027-03-28 14:30:00', NOW(), NOW()),
 (3015, 101, 28, 3, 'PENDING_ADMIN', 4, '2027-03-28 16:00:00', '初审同意，请管理员复核', NULL, NULL, NULL, '2027-03-28 15:00:00', NOW(), NOW()),
 (3016, 101, 34, 4, 'REJECTED', 5, '2027-03-28 17:00:00', '报名信息有误，请核对学号后重新提交', NULL, NULL, NULL, '2027-03-28 15:30:00', NOW(), NOW()),
 (3017, 101, 35, 4, 'WITHDRAWN', NULL, NULL, NULL, NULL, NULL, NULL, '2027-03-25 11:00:00', NOW(), NOW()),
 (3018, 103, 10, 1, 'APPROVED', 2, '2027-03-26 09:30:00', '同意参赛', 1, '2027-03-27 10:30:00', '复核通过', '2027-03-25 10:30:00', NOW(), NOW()),
 (3019, 103, 11, 1, 'APPROVED', 2, '2027-03-26 09:30:00', '同意参赛', 1, '2027-03-27 10:30:00', '复核通过', '2027-03-25 10:30:00', NOW(), NOW()),
 (3020, 103, 18, 2, 'APPROVED', 3, '2027-03-26 09:30:00', '同意参赛', 1, '2027-03-27 10:30:00', '复核通过', '2027-03-25 10:30:00', NOW(), NOW()),
 (3021, 103, 26, 3, 'APPROVED', 4, '2027-03-28 18:00:00', '同意参赛', 1, '2027-03-29 09:00:00', '复核通过', '2027-03-26 08:00:00', NOW(), NOW()),
 (3022, 102, 16, 1, 'APPROVED', 2, '2027-03-26 10:00:00', '同意参赛', 1, '2027-03-27 11:00:00', '复核通过', '2027-03-25 12:00:00', NOW(), NOW()),
 (3023, 102, 17, 1, 'APPROVED', 2, '2027-03-26 10:00:00', '同意参赛', 1, '2027-03-27 11:00:00', '复核通过', '2027-03-25 12:00:00', NOW(), NOW()),
 (3024, 102, 24, 2, 'APPROVED', 3, '2027-03-26 10:00:00', '同意参赛', 1, '2027-03-27 11:00:00', '复核通过', '2027-03-25 12:00:00', NOW(), NOW()),
 (3025, 102, 25, 2, 'APPROVED', 3, '2027-03-26 10:00:00', '同意参赛', 1, '2027-03-27 11:00:00', '复核通过', '2027-03-25 12:00:00', NOW(), NOW()),
 (3026, 102, 32, 3, 'APPROVED', 4, '2027-03-28 18:30:00', '同意参赛', 1, '2027-03-29 09:30:00', '复核通过', '2027-03-26 09:00:00', NOW(), NOW()),
 (3027, 102, 33, 3, 'APPROVED', 4, '2027-03-28 18:30:00', '同意参赛', 1, '2027-03-29 09:30:00', '复核通过', '2027-03-26 09:00:00', NOW(), NOW()),
 (3028, 104, 12, 1, 'APPROVED', 2, '2027-03-26 10:30:00', '同意参赛', 1, '2027-03-27 11:30:00', '复核通过', '2027-03-25 13:00:00', NOW(), NOW()),
 (3029, 104, 13, 1, 'APPROVED', 2, '2027-03-26 10:30:00', '同意参赛', 1, '2027-03-27 11:30:00', '复核通过', '2027-03-25 13:00:00', NOW(), NOW()),
 (3030, 104, 19, 2, 'APPROVED', 3, '2027-03-26 10:30:00', '同意参赛', 1, '2027-03-27 11:30:00', '复核通过', '2027-03-25 13:00:00', NOW(), NOW()),
 (3031, 104, 20, 2, 'APPROVED', 3, '2027-03-26 10:30:00', '同意参赛', 1, '2027-03-27 11:30:00', '复核通过', '2027-03-25 13:00:00', NOW(), NOW()),
 (3032, 104, 29, 3, 'APPROVED', 4, '2027-03-28 19:00:00', '同意参赛', 1, '2027-03-29 10:00:00', '复核通过', '2027-03-26 10:00:00', NOW(), NOW());

-- ---------- 11. 公告（第 2 届：1 条已发布 + 1 条草稿） ----------
INSERT INTO announcement (id, meet_id, title, content, status, publisher_id, published_at, create_time, update_time) VALUES
 (1, 2, '2027年春季运动会报名开始',
  '各位同学：2027年校园春季运动会报名通道已于3月20日开放，4月10日23:59截止。每人限报2个项目，请先联系本院领队审核，再由管理员复核。报名前请核对学号与参赛组别信息。',
  'PUBLISHED', 1, '2027-03-20 08:00:00', NOW(), NOW()),
 (2, 2, '比赛日程与场地安排（草稿）',
  '比赛拟定于4月15日至16日在田径场举行，具体赛程将在报名结束后统一编排并公布，请留意后续公告。',
  'DRAFT', 1, NULL, NOW(), NOW());

-- ---------- 12. 操作日志示例（报名 3014/3015/3016 的审核历史，供详情页追溯演示） ----------
INSERT INTO operation_log (meet_id, business_type, business_id, action, operator_id, reason, before_data, after_data, create_time, update_time) VALUES
 (2, 'REGISTRATION', 3014, 'SUBMIT', 23, NULL, NULL,
  '{"registrationId":3014,"eventId":101,"status":"PENDING_LEADER"}', '2027-03-28 14:30:00', '2027-03-28 14:30:00'),
 (2, 'REGISTRATION', 3015, 'SUBMIT', 28, NULL, NULL,
  '{"registrationId":3015,"eventId":101,"status":"PENDING_LEADER"}', '2027-03-28 15:00:00', '2027-03-28 15:00:00'),
 (2, 'REGISTRATION', 3015, 'LEADER_APPROVE', 4, NULL,
  '{"registrationId":3015,"status":"PENDING_LEADER"}',
  '{"registrationId":3015,"status":"PENDING_ADMIN"}', '2027-03-28 16:00:00', '2027-03-28 16:00:00'),
 (2, 'REGISTRATION', 3016, 'SUBMIT', 34, NULL, NULL,
  '{"registrationId":3016,"eventId":101,"status":"PENDING_LEADER"}', '2027-03-28 15:30:00', '2027-03-28 15:30:00'),
 (2, 'REGISTRATION', 3016, 'LEADER_REJECT', 5, '报名信息有误，请核对学号后重新提交',
  '{"registrationId":3016,"status":"PENDING_LEADER"}',
  '{"registrationId":3016,"status":"REJECTED"}', '2027-03-28 17:00:00', '2027-03-28 17:00:00');

SET FOREIGN_KEY_CHECKS = 1;
