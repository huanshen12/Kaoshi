package com.zhao.quiz.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class SchemaUpgradeRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SchemaUpgradeRunner.class);
    private final JdbcTemplate jdbcTemplate;

    public SchemaUpgradeRunner(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {
        try {
            ensureExamDurationColumn();
            ensureRecordExamIdColumn();
            ensureRecordAnswerTextColumn();
            ensureRecordReviewColumns();
            ensureRecordQuestionScoreTable();
            ensureRecordUniqueIndex();
            ensureTeacherMajorColumn();
            ensureTeacherClasseTable();
            ensureTeacherSubjectTable();
            ensureExamClasseTable();
            ensurePaperScoreSubColumn();
            ensurePaperScoreChePartialColumn();
            ensureClasseGradeAndMajorColumns();
            ensureStudentGradeColumn();
            ensureQuestionOwnershipColumns();
            ensurePaperOwnershipColumns();
            ensureExamOwnerTeacherIdColumn();
            ensureQuestionShareTable();
            ensurePaperShareTable();
            ensureGradeTable();
            ensureClasseGradeIdColumn();
            ensureStudentGradeIdColumn();
            ensureExamTargetGradeIdsColumn();
            ensureSubjectTable();
            ensureTeacherSubjectIdColumn();
            ensureQuestionSubjectIdColumn();
            ensurePaperSubjectIdColumn();
            ensureTeacherSubjectIdTable();
            ensureTeacherClassSubjectTable();
            ensureMajorTable();
            ensureClasseMajorIdColumn();
            ensureMajorGradeSubjectTable();
        } catch (Exception ex) {
            log.warn("Schema auto-upgrade skipped: {}", ex.getMessage());
        }
    }

    private void ensureExamDurationColumn() {
        if (hasColumn("exam", "exam_duration_minutes")) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE exam ADD COLUMN exam_duration_minutes INT(11) NOT NULL DEFAULT 60 COMMENT '答题时长(分钟)'");
        jdbcTemplate.execute("UPDATE exam SET exam_duration_minutes = CASE " +
                "WHEN exam_begin IS NOT NULL AND exam_end IS NOT NULL AND TIMESTAMPDIFF(MINUTE, exam_begin, exam_end) > 0 " +
                "THEN TIMESTAMPDIFF(MINUTE, exam_begin, exam_end) ELSE exam_duration_minutes END");
        log.info("Schema upgraded: exam.exam_duration_minutes");
    }

    private void ensureRecordExamIdColumn() {
        if (hasColumn("record", "exam_id")) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE record ADD COLUMN exam_id INT(20) NULL DEFAULT NULL COMMENT '考试ID'");
        log.info("Schema upgraded: record.exam_id");
    }

    private void ensureExamOwnerTeacherIdColumn() {
        if (hasColumn("exam", "owner_teacher_id")) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE exam ADD COLUMN owner_teacher_id INT(20) NULL DEFAULT NULL COMMENT '发布教师ID'");
        jdbcTemplate.execute("UPDATE exam e LEFT JOIN paper p ON e.paper_id = p.paper_id " +
                "SET e.owner_teacher_id = p.owner_teacher_id WHERE e.owner_teacher_id IS NULL");
        log.info("Schema upgraded: exam.owner_teacher_id");
    }

    private void ensureRecordAnswerTextColumn() {
        if (hasColumnType("record", "record_answer", "text")) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE record MODIFY COLUMN record_answer TEXT NULL COMMENT '答题记录'");
        log.info("Schema upgraded: record.record_answer TEXT");
    }

    private void ensureRecordReviewColumns() {
        if (!hasColumn("record", "record_auto_score")) {
            jdbcTemplate.execute("ALTER TABLE record ADD COLUMN record_auto_score INT(20) NULL DEFAULT NULL COMMENT '自动批阅分'");
            jdbcTemplate.execute("UPDATE record SET record_auto_score = record_score WHERE record_auto_score IS NULL");
            log.info("Schema upgraded: record.record_auto_score");
        }
        if (!hasColumn("record", "record_manual_score")) {
            jdbcTemplate.execute("ALTER TABLE record ADD COLUMN record_manual_score INT(20) NOT NULL DEFAULT 0 COMMENT '人工批阅分'");
            log.info("Schema upgraded: record.record_manual_score");
        }
        if (!hasColumn("record", "record_review_status")) {
            jdbcTemplate.execute("ALTER TABLE record ADD COLUMN record_review_status VARCHAR(20) NOT NULL DEFAULT 'completed' COMMENT 'pending|completed'");
            log.info("Schema upgraded: record.record_review_status");
        }
    }

    private void ensureRecordQuestionScoreTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS record_question_score (" +
                "id INT(20) NOT NULL AUTO_INCREMENT," +
                "record_id INT(20) NOT NULL," +
                "question_id INT(20) NOT NULL," +
                "score INT(20) NOT NULL DEFAULT 0," +
                "max_score INT(20) NOT NULL DEFAULT 0," +
                "comment VARCHAR(500) NULL DEFAULT NULL," +
                "grader_teacher_id INT(20) NULL DEFAULT NULL," +
                "graded_at DATETIME NULL DEFAULT NULL," +
                "PRIMARY KEY (id)," +
                "UNIQUE KEY uk_record_question_score (record_id, question_id)," +
                "KEY idx_rqs_record (record_id)," +
                "KEY idx_rqs_question (question_id)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8");
        log.info("Schema upgraded: record_question_score");
    }

    private void ensureRecordUniqueIndex() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.statistics " +
                        "WHERE table_schema = DATABASE() AND table_name = 'record' AND index_name = 'uk_record_student_exam'",
                Integer.class
        );
        if (count != null && count > 0) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE record ADD UNIQUE KEY uk_record_student_exam (student_id, exam_id)");
        log.info("Schema upgraded: uk_record_student_exam");
    }

    private boolean hasColumn(String tableName, String columnName) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns " +
                        "WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?",
                Integer.class,
                tableName,
                columnName
        );
        return count != null && count > 0;
    }

    private boolean hasColumnType(String tableName, String columnName, String dataType) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns " +
                        "WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ? AND data_type = ?",
                Integer.class,
                tableName,
                columnName,
                dataType
        );
        return count != null && count > 0;
    }

    private void ensureTeacherMajorColumn() {
        if (hasColumn("teacher", "teacher_major")) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE teacher ADD COLUMN teacher_major VARCHAR(128) NULL DEFAULT NULL COMMENT '专业方向'");
        log.info("Schema upgraded: teacher.teacher_major");
    }

    private void ensureTeacherClasseTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS teacher_classe (" +
                "id INT(20) NOT NULL AUTO_INCREMENT," +
                "teacher_id INT(20) NOT NULL," +
                "classe_id INT(20) NOT NULL," +
                "PRIMARY KEY (id)," +
                "UNIQUE KEY uk_teacher_classe (teacher_id, classe_id)," +
                "KEY idx_teacher_classe_teacher (teacher_id)," +
                "KEY idx_teacher_classe_classe (classe_id)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8");
        log.info("Schema upgraded: teacher_classe");
    }

    private void ensureTeacherSubjectTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS teacher_subject (" +
                "id INT(20) NOT NULL AUTO_INCREMENT," +
                "teacher_id INT(20) NOT NULL," +
                "subject_name VARCHAR(128) NOT NULL," +
                "PRIMARY KEY (id)," +
                "UNIQUE KEY uk_teacher_subject (teacher_id, subject_name)," +
                "KEY idx_teacher_subject_teacher (teacher_id)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8");
        log.info("Schema upgraded: teacher_subject");
    }

    private void ensureExamClasseTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS exam_classe (" +
                "id INT(20) NOT NULL AUTO_INCREMENT," +
                "exam_id INT(20) NOT NULL," +
                "classe_id INT(20) NOT NULL," +
                "PRIMARY KEY (id)," +
                "UNIQUE KEY uk_exam_classe (exam_id, classe_id)," +
                "KEY idx_exam_classe_exam (exam_id)," +
                "KEY idx_exam_classe_classe (classe_id)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8");
        log.info("Schema upgraded: exam_classe");
    }

    private void ensurePaperScoreSubColumn() {
        if (hasColumn("paper", "score_sub")) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE paper ADD COLUMN score_sub INT(11) NOT NULL DEFAULT 0 COMMENT '主观题分数'");
        log.info("Schema upgraded: paper.score_sub");
    }

    private void ensurePaperScoreChePartialColumn() {
        if (hasColumn("paper", "score_che_partial")) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE paper ADD COLUMN score_che_partial INT(11) NOT NULL DEFAULT 0 COMMENT '多选题漏选分数'");
        log.info("Schema upgraded: paper.score_che_partial");
    }

    private void ensureClasseGradeAndMajorColumns() {
        if (!hasColumn("classe", "classe_grade")) {
            jdbcTemplate.execute("ALTER TABLE classe ADD COLUMN classe_grade VARCHAR(32) NULL DEFAULT NULL COMMENT '年级'");
            log.info("Schema upgraded: classe.classe_grade");
        }
        if (!hasColumn("classe", "classe_major")) {
            jdbcTemplate.execute("ALTER TABLE classe ADD COLUMN classe_major VARCHAR(128) NULL DEFAULT NULL COMMENT '专业'");
            log.info("Schema upgraded: classe.classe_major");
        }
    }

    private void ensureStudentGradeColumn() {
        if (hasColumn("student", "student_grade")) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE student ADD COLUMN student_grade VARCHAR(32) NULL DEFAULT NULL COMMENT '学生年级'");
        jdbcTemplate.execute("UPDATE student s LEFT JOIN classe c ON s.classe_id = c.classe_id " +
                "SET s.student_grade = c.classe_grade WHERE s.student_grade IS NULL");
        log.info("Schema upgraded: student.student_grade");
    }

    private void ensureQuestionOwnershipColumns() {
        if (!hasColumn("question", "owner_teacher_id")) {
            jdbcTemplate.execute("ALTER TABLE question ADD COLUMN owner_teacher_id INT(20) NULL DEFAULT NULL COMMENT '试题创建教师ID'");
            log.info("Schema upgraded: question.owner_teacher_id");
        }
        if (!hasColumn("question", "visibility")) {
            jdbcTemplate.execute("ALTER TABLE question ADD COLUMN visibility VARCHAR(16) NOT NULL DEFAULT 'private' COMMENT 'private|public'");
            log.info("Schema upgraded: question.visibility");
        }
        if (!hasColumn("question", "question_sub_json")) {
            jdbcTemplate.execute("ALTER TABLE question ADD COLUMN question_sub_json TEXT NULL COMMENT '组合题子问题JSON'");
            log.info("Schema upgraded: question.question_sub_json");
        }
    }

    private void ensurePaperOwnershipColumns() {
        if (!hasColumn("paper", "owner_teacher_id")) {
            jdbcTemplate.execute("ALTER TABLE paper ADD COLUMN owner_teacher_id INT(20) NULL DEFAULT NULL COMMENT '试卷创建教师ID'");
            log.info("Schema upgraded: paper.owner_teacher_id");
        }
        if (!hasColumn("paper", "visibility")) {
            jdbcTemplate.execute("ALTER TABLE paper ADD COLUMN visibility VARCHAR(16) NOT NULL DEFAULT 'private' COMMENT 'private|shared'");
            log.info("Schema upgraded: paper.visibility");
        }
    }

    private void ensureQuestionShareTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS question_share (" +
                "id INT(20) NOT NULL AUTO_INCREMENT," +
                "question_id INT(20) NOT NULL," +
                "teacher_id INT(20) NOT NULL," +
                "can_edit TINYINT(1) NOT NULL DEFAULT 0," +
                "PRIMARY KEY (id)," +
                "UNIQUE KEY uk_question_share (question_id, teacher_id)," +
                "KEY idx_question_share_teacher (teacher_id)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8");
        log.info("Schema upgraded: question_share");
    }

    private void ensurePaperShareTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS paper_share (" +
                "id INT(20) NOT NULL AUTO_INCREMENT," +
                "paper_id INT(20) NOT NULL," +
                "teacher_id INT(20) NOT NULL," +
                "can_edit TINYINT(1) NOT NULL DEFAULT 0," +
                "PRIMARY KEY (id)," +
                "UNIQUE KEY uk_paper_share (paper_id, teacher_id)," +
                "KEY idx_paper_share_teacher (teacher_id)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8");
        log.info("Schema upgraded: paper_share");
    }

    private void ensureGradeTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS grade (" +
                "grade_id INT(20) NOT NULL AUTO_INCREMENT," +
                "grade_name VARCHAR(32) NOT NULL COMMENT '年级名称如2022级'," +
                "is_active TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用'," +
                "PRIMARY KEY (grade_id)," +
                "UNIQUE KEY uk_grade_name (grade_name)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8");
        log.info("Schema upgraded: grade");
    }

    private void ensureClasseGradeIdColumn() {
        if (hasColumn("classe", "grade_id")) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE classe ADD COLUMN grade_id INT(20) NULL DEFAULT NULL COMMENT '年级ID'");
        log.info("Schema upgraded: classe.grade_id");
    }

    private void ensureStudentGradeIdColumn() {
        if (hasColumn("student", "grade_id")) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE student ADD COLUMN grade_id INT(20) NULL DEFAULT NULL COMMENT '年级ID'");
        log.info("Schema upgraded: student.grade_id");
    }

    private void ensureExamTargetGradeIdsColumn() {
        if (hasColumn("exam", "target_grade_ids")) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE exam ADD COLUMN target_grade_ids VARCHAR(255) NULL DEFAULT NULL COMMENT '目标年级ID列表,逗号分隔'");
        log.info("Schema upgraded: exam.target_grade_ids");
    }

    private void ensureSubjectTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS subject (" +
                "subject_id INT(20) NOT NULL AUTO_INCREMENT," +
                "subject_name VARCHAR(64) NOT NULL COMMENT '科目名称'," +
                "subject_code VARCHAR(32) NULL DEFAULT NULL COMMENT '科目代码'," +
                "is_active TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用'," +
                "PRIMARY KEY (subject_id)," +
                "UNIQUE KEY uk_subject_name (subject_name)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8");
        log.info("Schema upgraded: subject");
    }

    private void ensureTeacherSubjectIdColumn() {
        if (hasColumn("teacher", "subject_id")) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE teacher ADD COLUMN subject_id INT(20) NULL DEFAULT NULL COMMENT '主授科目ID'");
        log.info("Schema upgraded: teacher.subject_id");
    }

    private void ensureQuestionSubjectIdColumn() {
        if (hasColumn("question", "subject_id")) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE question ADD COLUMN subject_id INT(20) NULL DEFAULT NULL COMMENT '所属科目ID'");
        log.info("Schema upgraded: question.subject_id");
    }

    private void ensurePaperSubjectIdColumn() {
        if (hasColumn("paper", "subject_id")) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE paper ADD COLUMN subject_id INT(20) NULL DEFAULT NULL COMMENT '所属科目ID'");
        log.info("Schema upgraded: paper.subject_id");
    }

    private void ensureTeacherSubjectIdTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS teacher_subject_id (" +
                "id INT(20) NOT NULL AUTO_INCREMENT," +
                "teacher_id INT(20) NOT NULL," +
                "subject_id INT(20) NOT NULL," +
                "PRIMARY KEY (id)," +
                "UNIQUE KEY uk_teacher_subject_id (teacher_id, subject_id)," +
                "KEY idx_teacher_subject_id_teacher (teacher_id)," +
                "KEY idx_teacher_subject_id_subject (subject_id)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8");
        log.info("Schema upgraded: teacher_subject_id");
    }

    private void ensureTeacherClassSubjectTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS teacher_class_subject (" +
                "id INT(20) NOT NULL AUTO_INCREMENT," +
                "teacher_id INT(20) NOT NULL," +
                "classe_id INT(20) NOT NULL," +
                "subject_id INT(20) NOT NULL," +
                "PRIMARY KEY (id)," +
                "UNIQUE KEY uk_teacher_class_subject (teacher_id, classe_id, subject_id)," +
                "KEY idx_tcs_teacher (teacher_id)," +
                "KEY idx_tcs_class_subject (classe_id, subject_id)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8");
        Integer existingAssignments = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM teacher_class_subject", Integer.class);
        if (existingAssignments != null && existingAssignments > 0) {
            log.info("Schema upgraded: teacher_class_subject");
            return;
        }
        jdbcTemplate.execute("INSERT IGNORE INTO teacher_class_subject(teacher_id, classe_id, subject_id) " +
                "SELECT tc.teacher_id, tc.classe_id, tsi.subject_id " +
                "FROM teacher_classe tc INNER JOIN teacher_subject_id tsi ON tc.teacher_id = tsi.teacher_id " +
                "WHERE tsi.subject_id IS NOT NULL AND tsi.subject_id > 0");
        jdbcTemplate.execute("INSERT IGNORE INTO teacher_class_subject(teacher_id, classe_id, subject_id) " +
                "SELECT tc.teacher_id, tc.classe_id, t.subject_id " +
                "FROM teacher_classe tc INNER JOIN teacher t ON tc.teacher_id = t.teacher_id " +
                "WHERE t.subject_id IS NOT NULL AND t.subject_id > 0");
        log.info("Schema upgraded: teacher_class_subject");
    }

    private void ensureMajorTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS major (" +
                "major_id INT(20) NOT NULL AUTO_INCREMENT," +
                "major_name VARCHAR(128) NOT NULL COMMENT '专业名称'," +
                "major_code VARCHAR(32) NULL DEFAULT NULL COMMENT '专业代码'," +
                "is_active TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用'," +
                "PRIMARY KEY (major_id)," +
                "UNIQUE KEY uk_major_name (major_name)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8");
        log.info("Schema upgraded: major");
    }

    private void ensureClasseMajorIdColumn() {
        if (hasColumn("classe", "major_id")) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE classe ADD COLUMN major_id INT(20) NULL DEFAULT NULL COMMENT '专业ID'");
        log.info("Schema upgraded: classe.major_id");
    }

    private void ensureMajorGradeSubjectTable() {
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS major_grade_subject (" +
                "id INT(20) NOT NULL AUTO_INCREMENT," +
                "major_id INT(20) NOT NULL," +
                "grade_id INT(20) NOT NULL," +
                "subject_id INT(20) NOT NULL," +
                "PRIMARY KEY (id)," +
                "UNIQUE KEY uk_major_grade_subject (major_id, grade_id, subject_id)," +
                "KEY idx_mgs_major_grade (major_id, grade_id)," +
                "KEY idx_mgs_subject (subject_id)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8");
        log.info("Schema upgraded: major_grade_subject");
    }
}
