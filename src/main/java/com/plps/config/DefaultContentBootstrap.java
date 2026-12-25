package com.plps.config;

import com.plps.content.entity.*;
import com.plps.content.mapper.ContentMapper;
import com.plps.content.mapper.PathTemplateMapper;
import com.plps.content.mapper.QuestionMapper;
import com.plps.user.entity.SysUser;
import com.plps.user.mapper.SysUserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * 幂等初始化基础课程体系（2 门课程、4 章节、8 知识点含先修关系、16 课时、标签、学习资源、16 道多题型题库及 1 套路径模板）。
 * 仅在 course 表为空时执行，不会覆盖人工维护数据。
 */
@Component
@Order(20)
public class DefaultContentBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DefaultContentBootstrap.class);

    private final ContentMapper contentMapper;
    private final QuestionMapper questionMapper;
    private final PathTemplateMapper pathTemplateMapper;
    private final SysUserMapper sysUserMapper;
    private final boolean enabled;

    public DefaultContentBootstrap(ContentMapper contentMapper,
                                   QuestionMapper questionMapper,
                                   PathTemplateMapper pathTemplateMapper,
                                   SysUserMapper sysUserMapper,
                                   @Value("${app.bootstrap-demo-accounts:true}") boolean enabled) {
        this.contentMapper = contentMapper;
        this.questionMapper = questionMapper;
        this.pathTemplateMapper = pathTemplateMapper;
        this.sysUserMapper = sysUserMapper;
        this.enabled = enabled;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled || contentMapper.countCourses() > 0) {
            return;
        }
        SysUser admin = sysUserMapper.selectByUsername("admin");
        Long adminId = admin != null ? admin.getId() : null;

        // 1. 标签
        Tag tagJava = insertTag("Java后端", "SKILL");
        Tag tagSpring = insertTag("Spring Boot", "TOPIC");
        Tag tagMysql = insertTag("MySQL", "SKILL");
        Tag tagCert = insertTag("Java工程师认证", "CERT");
        Tag tagArch = insertTag("Web工程实践", "TOPIC");

        // 2. 课程一：Java Web 核心开发
        Course cJava = insertCourse("JAVA-101", "Java Web 核心开发",
                "系统学习 Java 核心语法、面向对象设计、Spring Boot 自动装配及 Spring MVC 权限控制。",
                "INTERMEDIATE", new BigDecimal("6.5"), adminId);
        bindTags("COURSE", cJava.getId(), List.of(tagJava.getId(), tagSpring.getId(), tagCert.getId()));

        Chapter chJ1 = insertChapter(cJava.getId(), "第一章：Java 核心语法与面向对象", 1, new BigDecimal("3.0"));
        Chapter chJ2 = insertChapter(cJava.getId(), "第二章：Spring Boot 与 Web 工程架构", 2, new BigDecimal("3.5"));

        KnowledgePoint kpJavaBase = insertKp("KP-JAVA-BASE", cJava.getId(), "Java 语法与集合框架",
                "掌握常用集合类（List、Set、Map）的底层特性与使用场景。", "BEGINNER");
        KnowledgePoint kpJavaOop = insertKp("KP-JAVA-OOP", cJava.getId(), "面向对象与异常处理",
                "理解封装、继承、多态与接口设计，规范处理业务异常。", "BEGINNER");
        KnowledgePoint kpSpringIoc = insertKp("KP-SPRING-IOC", cJava.getId(), "Spring IoC 与依赖注入",
                "掌握 Bean 生命周期、构造器注入与配置类装配机制。", "INTERMEDIATE");
        KnowledgePoint kpSpringMvc = insertKp("KP-SPRING-MVC", cJava.getId(), "Spring MVC 与权限拦截",
                "掌握 RESTful 接口设计、参数校验、拦截器认证与角色权限控制。", "INTERMEDIATE");

        bindTags("KP", kpJavaBase.getId(), List.of(tagJava.getId()));
        bindTags("KP", kpJavaOop.getId(), List.of(tagJava.getId(), tagCert.getId()));
        bindTags("KP", kpSpringIoc.getId(), List.of(tagSpring.getId(), tagArch.getId()));
        bindTags("KP", kpSpringMvc.getId(), List.of(tagSpring.getId(), tagArch.getId(), tagCert.getId()));

        Lesson l1 = insertLesson(cJava.getId(), chJ1.getId(), kpJavaBase.getId(), "ArrayList 与 HashMap 核心原理解析", 1, 45);
        Lesson l2 = insertLesson(cJava.getId(), chJ1.getId(), kpJavaBase.getId(), "Stream 流与集合数据处理实战", 2, 45);
        Lesson l3 = insertLesson(cJava.getId(), chJ1.getId(), kpJavaOop.getId(), "面向对象三大特性与接口抽象", 3, 45);
        Lesson l4 = insertLesson(cJava.getId(), chJ1.getId(), kpJavaOop.getId(), "自定义异常体系与全局异常设计", 4, 45);
        Lesson l5 = insertLesson(cJava.getId(), chJ2.getId(), kpSpringIoc.getId(), "Spring 容器与依赖注入最佳实践", 1, 50);
        Lesson l6 = insertLesson(cJava.getId(), chJ2.getId(), kpSpringIoc.getId(), "Spring Boot 自动配置与环境参数管理", 2, 50);
        Lesson l7 = insertLesson(cJava.getId(), chJ2.getId(), kpSpringMvc.getId(), "RESTful 控制器与 Bean Validation 参数校验", 3, 55);
        Lesson l8 = insertLesson(cJava.getId(), chJ2.getId(), kpSpringMvc.getId(), "HandlerInterceptor 登录态与角色权限校验", 4, 55);

        // 3. 课程二：MySQL 数据库设计与 MyBatis 实践
        Course cDb = insertCourse("DB-201", "MySQL 数据库设计与 MyBatis 实践",
                "覆盖关系型数据库建表规范、索引优化、MyBatis 动态 SQL 映射以及事务并发控制。",
                "INTERMEDIATE", new BigDecimal("6.0"), adminId);
        bindTags("COURSE", cDb.getId(), List.of(tagMysql.getId(), tagJava.getId(), tagArch.getId()));

        Chapter chD1 = insertChapter(cDb.getId(), "第一章：MySQL 表结构设计与索引调优", 1, new BigDecimal("3.0"));
        Chapter chD2 = insertChapter(cDb.getId(), "第二章：MyBatis 持久层与事务控制", 2, new BigDecimal("3.0"));

        KnowledgePoint kpSqlBase = insertKp("KP-SQL-BASE", cDb.getId(), "SQL 查询与表结构规范",
                "掌握范式设计、主键外键约束、多表联查与分组聚合。", "BEGINNER");
        KnowledgePoint kpSqlIndex = insertKp("KP-SQL-INDEX", cDb.getId(), "B+Tree 索引与执行计划优化",
                "理解联合索引最左前缀原则、EXPLAIN 分析与慢查询定位。", "INTERMEDIATE");
        KnowledgePoint kpMybatis = insertKp("KP-MYBATIS-CORE", cDb.getId(), "MyBatis Mapper 与动态 SQL",
                "掌握 XML 映射文件、防 SQL 注入参数绑定及一对多结果映射。", "INTERMEDIATE");
        KnowledgePoint kpTxLock = insertKp("KP-TX-LOCK", cDb.getId(), "事务隔离级别与幂等防重设计",
                "掌握 ACID 特性、Spring 事务传播行为及唯一索引/乐观锁防重实践。", "ADVANCED");

        bindTags("KP", kpSqlBase.getId(), List.of(tagMysql.getId()));
        bindTags("KP", kpSqlIndex.getId(), List.of(tagMysql.getId(), tagCert.getId()));
        bindTags("KP", kpMybatis.getId(), List.of(tagJava.getId(), tagMysql.getId()));
        bindTags("KP", kpTxLock.getId(), List.of(tagMysql.getId(), tagArch.getId()));

        Lesson l9 = insertLesson(cDb.getId(), chD1.getId(), kpSqlBase.getId(), "业务实体建模与 InnoDB 建表规范", 1, 45);
        Lesson l10 = insertLesson(cDb.getId(), chD1.getId(), kpSqlBase.getId(), "多表 JOIN 与聚合统计查询实战", 2, 45);
        Lesson l11 = insertLesson(cDb.getId(), chD1.getId(), kpSqlIndex.getId(), "聚簇索引、联合索引与回表原理解析", 3, 45);
        Lesson l12 = insertLesson(cDb.getId(), chD1.getId(), kpSqlIndex.getId(), "EXPLAIN 执行计划分析与慢 SQL 优化", 4, 45);
        Lesson l13 = insertLesson(cDb.getId(), chD2.getId(), kpMybatis.getId(), "MyBatis XML 映射与动态条件标签", 1, 45);
        Lesson l14 = insertLesson(cDb.getId(), chD2.getId(), kpMybatis.getId(), "参数绑定 #{} 与防 SQL 注入规范", 2, 45);
        Lesson l15 = insertLesson(cDb.getId(), chD2.getId(), kpTxLock.getId(), "MySQL 事务隔离级别与 @Transactional 实践", 3, 45);
        Lesson l16 = insertLesson(cDb.getId(), chD2.getId(), kpTxLock.getId(), "唯一约束与乐观锁实现业务操作幂等", 4, 45);

        // 4. 知识点先修依赖关系（DAG）
        contentMapper.insertPrerequisite(kpJavaOop.getId(), kpJavaBase.getId());
        contentMapper.insertPrerequisite(kpSpringIoc.getId(), kpJavaOop.getId());
        contentMapper.insertPrerequisite(kpSpringMvc.getId(), kpSpringIoc.getId());
        contentMapper.insertPrerequisite(kpSqlIndex.getId(), kpSqlBase.getId());
        contentMapper.insertPrerequisite(kpMybatis.getId(), kpSqlBase.getId());
        contentMapper.insertPrerequisite(kpMybatis.getId(), kpSpringIoc.getId());
        contentMapper.insertPrerequisite(kpTxLock.getId(), kpSqlIndex.getId());
        contentMapper.insertPrerequisite(kpTxLock.getId(), kpMybatis.getId());

        // 5. 示例学习资源
        insertResource(kpJavaBase.getId(), l1.getId(), "DOCUMENT", "Java 集合框架速查手册", "https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/Collection.html", adminId);
        insertResource(kpSpringMvc.getId(), l8.getId(), "DOCUMENT", "Spring Web MVC 拦截器开发指南", "https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-config/interceptors.html", adminId);
        insertResource(kpSqlIndex.getId(), l11.getId(), "VIDEO", "MySQL 8.0 InnoDB 索引结构精讲视频", "https://dev.mysql.com/doc/refman/8.0/en/optimization-indexes.html", adminId);
        insertResource(kpMybatis.getId(), l13.getId(), "DOCUMENT", "MyBatis 3 动态 SQL 官方参考", "https://mybatis.org/mybatis-3/zh_CN/dynamic-sql.html", adminId);

        // 6. 题库（每个知识点 2 题，共 16 题，涵盖单选、多选、填空及 ENTRANCE/QUIZ/STAGE/ALL）
        insertQuestion(kpJavaBase.getId(), "SINGLE_CHOICE",
                "在 Java 集合框架中，哪种集合适合按 Key 高效查找且不保证插入顺序？",
                "[\"A. ArrayList\",\"B. HashMap\",\"C. LinkedList\",\"D. TreeSet\"]",
                "B", "EASY", "ALL");
        insertQuestion(kpJavaBase.getId(), "FILL_BLANK",
                "Java 中用于存储不重复元素集合的顶层接口名称是____。",
                null, "Set|java.util.Set", "EASY", "ENTRANCE");

        insertQuestion(kpJavaOop.getId(), "MULTI_CHOICE",
                "以下哪些属于面向对象编程的三大基本特征？（多选）",
                "[\"A. 封装\",\"B. 继承\",\"C. 多态\",\"D. 反射\"]",
                "A,B,C", "EASY", "ALL");
        insertQuestion(kpJavaOop.getId(), "SINGLE_CHOICE",
                "在 Java 异常处理中，哪一类异常在编译期不强制要求捕获或声明抛出？",
                "[\"A. IOException\",\"B. SQLException\",\"C. RuntimeException\",\"D. ClassNotFoundException\"]",
                "C", "MEDIUM", "ALL");

        insertQuestion(kpSpringIoc.getId(), "SINGLE_CHOICE",
                "Spring 官方最推荐的依赖注入方式是哪一种？",
                "[\"A. 字段注入(@Autowired字段)\",\"B. 构造器注入\",\"C. 静态变量注入\",\"D. 手动 new 实例\"]",
                "B", "MEDIUM", "ALL");
        insertQuestion(kpSpringIoc.getId(), "FILL_BLANK",
                "Spring IoC 容器中由框架创建和管理的对象通常被称为____。",
                null, "Bean|Spring Bean|bean", "EASY", "ENTRANCE");

        insertQuestion(kpSpringMvc.getId(), "SINGLE_CHOICE",
                "当已登录用户尝试访问超出其角色权限的接口时，服务端应返回哪种 HTTP 状态码？",
                "[\"A. 200\",\"B. 401\",\"C. 403\",\"D. 404\"]",
                "C", "MEDIUM", "ALL");
        insertQuestion(kpSpringMvc.getId(), "MULTI_CHOICE",
                "在 Spring MVC 拦截器 HandlerInterceptor 中，以下哪些方法是其标准回调方法？（多选）",
                "[\"A. preHandle\",\"B. postHandle\",\"C. afterCompletion\",\"D. onDestroy\"]",
                "A,B,C", "MEDIUM", "ALL");

        insertQuestion(kpSqlBase.getId(), "SINGLE_CHOICE",
                "在 SQL 查询中，用于对分组后的聚合结果进行过滤的关键字是？",
                "[\"A. WHERE\",\"B. HAVING\",\"C. ORDER BY\",\"D. DISTINCT\"]",
                "B", "EASY", "ALL");
        insertQuestion(kpSqlBase.getId(), "FILL_BLANK",
                "MySQL 中支持事务和行级锁的默认存储引擎名称是____。",
                null, "InnoDB|innodb", "EASY", "ENTRANCE");

        insertQuestion(kpSqlIndex.getId(), "SINGLE_CHOICE",
                "对于联合索引 (a, b, c)，以下哪个查询条件无法有效利用最左前缀原则？",
                "[\"A. WHERE a = 1\",\"B. WHERE a = 1 AND b = 2\",\"C. WHERE b = 2 AND c = 3\",\"D. WHERE a = 1 AND b = 2 AND c = 3\"]",
                "C", "MEDIUM", "ALL");
        insertQuestion(kpSqlIndex.getId(), "FILL_BLANK",
                "在 MySQL 中查看一条 SELECT 语句执行计划的关键字是____。",
                null, "EXPLAIN|explain", "MEDIUM", "ALL");

        insertQuestion(kpMybatis.getId(), "SINGLE_CHOICE",
                "在 MyBatis XML 中，为了防止 SQL 注入应优先使用哪种参数占位符？",
                "[\"A. ${param}\",\"B. #{param}\",\"C. %{param}\",\"D. @{param}\"]",
                "B", "EASY", "ALL");
        insertQuestion(kpMybatis.getId(), "MULTI_CHOICE",
                "以下哪些是 MyBatis 常用的动态 SQL 标签？（多选）",
                "[\"A. <if>\",\"B. <where>\",\"C. <foreach>\",\"D. <switch>\"]",
                "A,B,C", "MEDIUM", "ALL");

        insertQuestion(kpTxLock.getId(), "SINGLE_CHOICE",
                "MySQL InnoDB 存储引擎默认的事务隔离级别是？",
                "[\"A. READ UNCOMMITTED\",\"B. READ COMMITTED\",\"C. REPEATABLE READ\",\"D. SERIALIZABLE\"]",
                "C", "MEDIUM", "ALL");
        insertQuestion(kpTxLock.getId(), "FILL_BLANK",
                "在并发更新场景下，通过版本号或状态条件（如 WHERE replan_applied = 0）控制单次生效的机制称为____锁。",
                null, "乐观|乐观锁", "HARD", "ALL");

        // 7. 默认路径模板
        PathTemplate tpl = new PathTemplate();
        tpl.setTemplateName("Java Web 后端工程师标准成长路径");
        tpl.setTargetAudience("具备基础编程经验、目标胜任 Java Web 后端开发的学员");
        tpl.setDescription("按「Java 基础夯实 → 数据库与持久层 → Spring Web 工程与并发事务」三阶段循序渐进。");
        tpl.setTotalHours(new BigDecimal("6.5"));
        tpl.setStatus(1);
        tpl.setCreatedBy(adminId);
        pathTemplateMapper.insertTemplate(tpl);

        insertTplItem(tpl.getId(), 1, "第一阶段：Java 与 SQL 基础夯实", cJava.getId(), chJ1.getId(), l1.getId(), kpJavaBase.getId(), 1, 45);
        insertTplItem(tpl.getId(), 1, "第一阶段：Java 与 SQL 基础夯实", cJava.getId(), chJ1.getId(), l3.getId(), kpJavaOop.getId(), 2, 45);
        insertTplItem(tpl.getId(), 1, "第一阶段：Java 与 SQL 基础夯实", cDb.getId(), chD1.getId(), l9.getId(), kpSqlBase.getId(), 3, 45);
        insertTplItem(tpl.getId(), 2, "第二阶段：Spring 与 MyBatis 核心实战", cJava.getId(), chJ2.getId(), l5.getId(), kpSpringIoc.getId(), 1, 50);
        insertTplItem(tpl.getId(), 2, "第二阶段：Spring 与 MyBatis 核心实战", cDb.getId(), chD2.getId(), l13.getId(), kpMybatis.getId(), 2, 45);
        insertTplItem(tpl.getId(), 2, "第二阶段：Spring 与 MyBatis 核心实战", cJava.getId(), chJ2.getId(), l8.getId(), kpSpringMvc.getId(), 3, 55);
        insertTplItem(tpl.getId(), 3, "第三阶段：索引优化与高可靠事务设计", cDb.getId(), chD1.getId(), l11.getId(), kpSqlIndex.getId(), 1, 45);
        insertTplItem(tpl.getId(), 3, "第三阶段：索引优化与高可靠事务设计", cDb.getId(), chD2.getId(), l16.getId(), kpTxLock.getId(), 2, 45);

        log.info("Initialized default curriculum: 2 courses, 8 knowledge points, 16 lessons, 16 questions, 1 template");
    }

    private Tag insertTag(String name, String category) {
        Tag existing = contentMapper.selectTagByName(name);
        if (existing != null) return existing;
        Tag tag = new Tag();
        tag.setName(name);
        tag.setCategory(category);
        contentMapper.insertTag(tag);
        return tag;
    }

    private Course insertCourse(String code, String title, String desc, String diff, BigDecimal hours, Long createdBy) {
        Course c = new Course();
        c.setCourseCode(code);
        c.setTitle(title);
        c.setDescription(desc);
        c.setDifficulty(diff);
        c.setTotalHours(hours);
        c.setStatus(1);
        c.setCreatedBy(createdBy);
        contentMapper.insertCourse(c);
        return c;
    }

    private Chapter insertChapter(Long courseId, String title, int sortOrder, BigDecimal hours) {
        Chapter ch = new Chapter();
        ch.setCourseId(courseId);
        ch.setTitle(title);
        ch.setSortOrder(sortOrder);
        ch.setEstimatedHours(hours);
        contentMapper.insertChapter(ch);
        return ch;
    }

    private KnowledgePoint insertKp(String code, Long courseId, String name, String desc, String diff) {
        KnowledgePoint kp = new KnowledgePoint();
        kp.setKpCode(code);
        kp.setCourseId(courseId);
        kp.setName(name);
        kp.setDescription(desc);
        kp.setDifficulty(diff);
        contentMapper.insertKp(kp);
        return kp;
    }

    private Lesson insertLesson(Long courseId, Long chapterId, Long kpId, String title, int sortOrder, int minutes) {
        Lesson l = new Lesson();
        l.setCourseId(courseId);
        l.setChapterId(chapterId);
        l.setKpId(kpId);
        l.setTitle(title);
        l.setSortOrder(sortOrder);
        l.setEstimatedMinutes(minutes);
        contentMapper.insertLesson(l);
        return l;
    }

    private void bindTags(String type, Long targetId, List<Long> tagIds) {
        for (Long tid : tagIds) {
            contentMapper.insertTagRel(type, targetId, tid);
        }
    }

    private void insertResource(Long kpId, Long lessonId, String type, String title, String url, Long uploadedBy) {
        LearningResource r = new LearningResource();
        r.setKpId(kpId);
        r.setLessonId(lessonId);
        r.setResourceType(type);
        r.setTitle(title);
        r.setResourceUrl(url);
        r.setFileSize(0L);
        r.setUploadedBy(uploadedBy);
        contentMapper.insertResource(r);
    }

    private void insertQuestion(Long kpId, String type, String stem, String optionsJson,
                                String answer, String diff, String scope) {
        Question q = new Question();
        q.setKpId(kpId);
        q.setQuestionType(type);
        q.setStem(stem);
        q.setOptionsJson(optionsJson);
        q.setCorrectAnswer(answer);
        q.setScore(new BigDecimal("10.00"));
        q.setDifficulty(diff);
        q.setUsageScope(scope);
        q.setStatus(1);
        questionMapper.insert(q);
    }

    private void insertTplItem(Long templateId, int stageNo, String stageName, Long courseId, Long chapterId,
                               Long lessonId, Long kpId, int sortOrder, int minutes) {
        PathTemplateItem item = new PathTemplateItem();
        item.setTemplateId(templateId);
        item.setStageNo(stageNo);
        item.setStageName(stageName);
        item.setCourseId(courseId);
        item.setChapterId(chapterId);
        item.setLessonId(lessonId);
        item.setKpId(kpId);
        item.setSortOrder(sortOrder);
        item.setEstimatedMinutes(minutes);
        pathTemplateMapper.insertItem(item);
    }
}
