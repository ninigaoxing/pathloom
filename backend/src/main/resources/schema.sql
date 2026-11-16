-- ============================================================
-- 知径 Pathloom 数据库结构
-- MySQL 8.0 / utf8mb4
-- ============================================================

CREATE TABLE IF NOT EXISTS `user` (
  id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  username       VARCHAR(50)  NOT NULL COMMENT '登录名',
  password       VARCHAR(100) NOT NULL COMMENT 'BCrypt 密文',
  nickname       VARCHAR(50)  NOT NULL DEFAULT '' COMMENT '昵称',
  major          VARCHAR(80)           DEFAULT NULL COMMENT '专业',
  target_course  VARCHAR(80)           DEFAULT NULL COMMENT '目标课程',
  weekly_hours   INT          NOT NULL DEFAULT 8 COMMENT '每周可投入小时',
  preference     VARCHAR(20)  NOT NULL DEFAULT '图示优先' COMMENT '学习偏好',
  onboarded      TINYINT      NOT NULL DEFAULT 0 COMMENT '是否完成引导',
  created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户与学习档案';

CREATE TABLE IF NOT EXISTS course (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  code        VARCHAR(20) NOT NULL COMMENT '课程编码',
  name        VARCHAR(80) NOT NULL COMMENT '课程名称',
  description VARCHAR(300)         DEFAULT NULL,
  accent      VARCHAR(20) NOT NULL DEFAULT '#3A5BD9' COMMENT '主题色',
  sort_order  INT         NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_course_code (code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '课程';

CREATE TABLE IF NOT EXISTS knowledge_point (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  course_id   BIGINT       NOT NULL,
  code        VARCHAR(30)  NOT NULL COMMENT '知识点编码',
  name        VARCHAR(80)  NOT NULL,
  chapter     VARCHAR(60)  NOT NULL COMMENT '所属章节',
  summary     VARCHAR(300)          DEFAULT NULL,
  difficulty  TINYINT      NOT NULL DEFAULT 3 COMMENT '1-5',
  est_minutes INT          NOT NULL DEFAULT 45 COMMENT '建议学习时长(分钟)',
  sort_order  INT          NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_kp_course_code (course_id, code),
  KEY idx_kp_course (course_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '知识点';

CREATE TABLE IF NOT EXISTS kp_relation (
  id            BIGINT      NOT NULL AUTO_INCREMENT,
  course_id     BIGINT      NOT NULL,
  source_id     BIGINT      NOT NULL COMMENT '起点知识点',
  target_id     BIGINT      NOT NULL COMMENT '终点知识点',
  relation_type VARCHAR(20) NOT NULL DEFAULT 'prerequisite' COMMENT 'prerequisite=前置 / related=关联',
  PRIMARY KEY (id),
  UNIQUE KEY uk_relation (course_id, source_id, target_id, relation_type),
  KEY idx_relation_course (course_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '知识点关系';

CREATE TABLE IF NOT EXISTS user_kp_mastery (
  id         BIGINT   NOT NULL AUTO_INCREMENT,
  user_id    BIGINT   NOT NULL,
  kp_id      BIGINT   NOT NULL,
  mastery    INT      NOT NULL DEFAULT 45 COMMENT '掌握度 0-100',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mastery (user_id, kp_id),
  KEY idx_mastery_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户知识点掌握度';

CREATE TABLE IF NOT EXISTS learning_goal (
  id           BIGINT      NOT NULL AUTO_INCREMENT,
  user_id      BIGINT      NOT NULL,
  course_id    BIGINT      NOT NULL,
  goal_text    VARCHAR(200) NOT NULL COMMENT '学习目标',
  deadline     DATE                 DEFAULT NULL,
  weekly_hours INT         NOT NULL DEFAULT 8,
  status       VARCHAR(20) NOT NULL DEFAULT 'active',
  created_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_goal_user (user_id, course_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '学习目标';

CREATE TABLE IF NOT EXISTS study_plan (
  id         BIGINT       NOT NULL AUTO_INCREMENT,
  goal_id    BIGINT       NOT NULL,
  user_id    BIGINT       NOT NULL,
  source     VARCHAR(10)  NOT NULL DEFAULT 'AI' COMMENT 'AI / RULE',
  summary    VARCHAR(500)          DEFAULT NULL COMMENT 'AI 生成的路径摘要',
  total_weeks INT         NOT NULL DEFAULT 1,
  created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_plan_goal (goal_id),
  KEY idx_plan_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '学习计划';

CREATE TABLE IF NOT EXISTS plan_task (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  plan_id     BIGINT       NOT NULL,
  user_id     BIGINT       NOT NULL,
  week_index  INT          NOT NULL DEFAULT 1,
  kp_id       BIGINT                DEFAULT NULL,
  title       VARCHAR(120) NOT NULL,
  detail      VARCHAR(500)          DEFAULT NULL,
  est_minutes INT          NOT NULL DEFAULT 45,
  sort_order  INT          NOT NULL DEFAULT 0,
  status      VARCHAR(10)  NOT NULL DEFAULT 'todo' COMMENT 'todo / done',
  done_at     DATETIME              DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_task_plan (plan_id, week_index),
  KEY idx_task_user (user_id, status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '计划任务';

CREATE TABLE IF NOT EXISTS wrong_question (
  id             BIGINT        NOT NULL AUTO_INCREMENT,
  user_id        BIGINT        NOT NULL,
  course_id      BIGINT        NOT NULL,
  stem           VARCHAR(1000) NOT NULL COMMENT '题干',
  my_answer      VARCHAR(500)           DEFAULT NULL,
  correct_answer VARCHAR(500)           DEFAULT NULL,
  kp_id          BIGINT                 DEFAULT NULL COMMENT '归因知识点',
  cause          VARCHAR(500)           DEFAULT NULL COMMENT '错因分析',
  suggestion     VARCHAR(1000)          DEFAULT NULL COMMENT '改进建议',
  practice       VARCHAR(1000)          DEFAULT NULL COMMENT '推荐练习',
  mastery_delta  INT           NOT NULL DEFAULT 0,
  created_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_wrong_user (user_id, course_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '错题与诊断结果';

CREATE TABLE IF NOT EXISTS ai_log (
  id         BIGINT        NOT NULL AUTO_INCREMENT,
  user_id    BIGINT                 DEFAULT NULL,
  scene      VARCHAR(30)   NOT NULL COMMENT 'plan / diagnose',
  request    VARCHAR(2000)          DEFAULT NULL,
  response   MEDIUMTEXT             DEFAULT NULL,
  status     VARCHAR(20)   NOT NULL DEFAULT 'success' COMMENT 'success / fallback / error',
  latency_ms INT           NOT NULL DEFAULT 0,
  created_at DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_ai_log_user (user_id, scene, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '大模型调用审计日志';
