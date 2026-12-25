window.PLPS_CONTENT = (function ($) {
    'use strict';

    var esc = PLPS.escapeHtml;
    var cache = {
        courses: [],
        kps: [],
        lessons: [],
        tags: [],
        activeTab: 'courses',
        selectedCourseId: null
    };

    function difficultyBadge(d) {
        var map = {
            BEGINNER: ['入门', 'badge-ok'],
            INTERMEDIATE: ['进阶', 'badge-info'],
            ADVANCED: ['高级', 'badge-warn'],
            EASY: ['简单', 'badge-ok'],
            MEDIUM: ['中等', 'badge-info'],
            HARD: ['困难', 'badge-danger']
        };
        var item = map[d] || [d || '-', 'badge-neutral'];
        return '<span class="badge ' + item[1] + '">' + esc(item[0]) + '</span>';
    }

    function questionTypeLabel(t) {
        var map = { SINGLE_CHOICE: '单选题', MULTI_CHOICE: '多选题', FILL_BLANK: '填空题' };
        return map[t] || t;
    }

    function scopeLabel(s) {
        var map = { ENTRANCE: '入学测评', QUIZ: '课时测验', STAGE: '阶段测评', ALL: '通用' };
        return map[s] || s;
    }

    function resourceTypeLabel(t) {
        var map = { VIDEO: '视频', DOCUMENT: '文档', QUESTION_BANK: '题库资料' };
        return map[t] || t;
    }

    function tagCategoryLabel(c) {
        var map = { SKILL: '技能', CERT: '认证', TOPIC: '主题', GENERAL: '通用' };
        return map[c] || c;
    }

    function warningLevelBadge(l) {
        if (l === 'HIGH') return '<span class="badge badge-danger">高优先级</span>';
        if (l === 'LOW') return '<span class="badge badge-neutral">低优先级</span>';
        return '<span class="badge badge-warn">中优先级</span>';
    }

    function showModal(title, bodyHtml, footerHtml, large) {
        var html = '<div id="dyn-modal" class="modal-backdrop open" role="dialog" aria-modal="true">'
            + '<div class="modal-dialog' + (large ? ' modal-dialog-lg' : '') + '">'
            + '<div class="modal-header"><h3>' + esc(title) + '</h3>'
            + '<button type="button" class="modal-close" id="dyn-modal-close">&times;</button></div>'
            + '<div class="modal-body">' + bodyHtml + '</div>'
            + '<div class="modal-footer">' + footerHtml + '</div>'
            + '</div></div>';
        $('#dynamic-modal-root').html(html);
        $('#dyn-modal-close, #dyn-modal-cancel').on('click', closeModal);
        $('#dyn-modal').on('click', function (e) {
            if (e.target === this) closeModal();
        });
    }

    function closeModal() {
        $('#dynamic-modal-root').empty();
    }

    function refreshBaseCache() {
        return $.when(
            PLPS.api({ url: '/api/admin/courses' }).done(function (d) { cache.courses = d || []; }),
            PLPS.api({ url: '/api/admin/knowledge-points' }).done(function (d) { cache.kps = d || []; }),
            PLPS.api({ url: '/api/admin/tags' }).done(function (d) { cache.tags = d || []; }),
            PLPS.api({ url: '/api/admin/lessons' }).done(function (d) { cache.lessons = d || []; })
        );
    }

    /* ============================================================
     *  课程与内容管理主入口 (/admin/content)
     * ============================================================ */
    function renderContentManagement() {
        $('#app-content').html(
            '<div class="tabs" id="content-tabs">'
            + '<button type="button" class="tab-btn active" data-tab="courses">课程与章节</button>'
            + '<button type="button" class="tab-btn" data-tab="kps">知识点与先修</button>'
            + '<button type="button" class="tab-btn" data-tab="resources">学习资源</button>'
            + '<button type="button" class="tab-btn" data-tab="questions">题库管理</button>'
            + '<button type="button" class="tab-btn" data-tab="templates">路径模板库</button>'
            + '<button type="button" class="tab-btn" data-tab="tags">标签管理</button>'
            + '</div>'
            + '<div id="content-tab-panel"></div>'
        );

        $('#content-tabs').on('click', '.tab-btn', function () {
            cache.activeTab = $(this).data('tab');
            $('#content-tabs .tab-btn').removeClass('active');
            $(this).addClass('active');
            renderActiveTab();
        });

        refreshBaseCache().always(function () {
            renderActiveTab();
        });
    }

    function renderActiveTab() {
        if (cache.activeTab === 'courses') renderCoursesTab();
        else if (cache.activeTab === 'kps') renderKpsTab();
        else if (cache.activeTab === 'resources') renderResourcesTab();
        else if (cache.activeTab === 'questions') renderQuestionsTab();
        else if (cache.activeTab === 'templates') renderTemplatesTab();
        else if (cache.activeTab === 'tags') renderTagsTab();
    }

    /* ==================== Tab 1: 课程与章节课时 ==================== */
    function renderCoursesTab() {
        var tagOpts = '<option value="">全部标签</option>' + cache.tags.map(function (t) {
            return '<option value="' + t.id + '">' + esc(t.name) + '</option>';
        }).join('');

        $('#content-tab-panel').html(
            '<section class="panel">'
            + '<div class="panel-header">'
            + '<div><h2 class="panel-title">课程列表</h2><p class="panel-desc">维护课程基础信息、难度标签，并管理下属章节与课时结构。</p></div>'
            + '<button type="button" id="btn-new-course" class="btn btn-primary">+ 新增课程</button>'
            + '</div>'
            + '<div class="toolbar"><div class="toolbar-filters">'
            + '<input id="cf-keyword" class="form-control" placeholder="搜索课程名称或编码">'
            + '<select id="cf-diff" class="form-control"><option value="">全部难度</option><option value="BEGINNER">入门</option><option value="INTERMEDIATE">进阶</option><option value="ADVANCED">高级</option></select>'
            + '<select id="cf-tag" class="form-control">' + tagOpts + '</select>'
            + '<button type="button" id="btn-filter-courses" class="btn btn-secondary">筛选</button>'
            + '</div></div>'
            + '<div class="table-wrap"><table class="data-table"><thead><tr>'
            + '<th>编码</th><th>课程名称</th><th>难度</th><th>标签</th><th>结构规模</th><th>总学时</th><th>状态</th><th>操作</th>'
            + '</tr></thead><tbody id="course-tbody"></tbody></table></div>'
            + '</section>'
            + '<div id="course-tree-section"></div>'
        );

        loadCourseRows();
        $('#btn-filter-courses').on('click', loadCourseRows);
        $('#btn-new-course').on('click', function () { openCourseModal(null); });
    }

    function loadCourseRows() {
        var params = {};
        var kw = $.trim($('#cf-keyword').val());
        var diff = $('#cf-diff').val();
        var tagId = $('#cf-tag').val();
        if (kw) params.keyword = kw;
        if (diff) params.difficulty = diff;
        if (tagId) params.tagId = tagId;

        PLPS.api({ url: '/api/admin/courses', data: params }).done(function (list) {
            cache.courses = list || [];
            if (!list.length) {
                $('#course-tbody').html('<tr><td colspan="8" style="text-align:center;color:var(--ink-muted);padding:26px;">暂无符合条件的课程</td></tr>');
                return;
            }
            var rows = list.map(function (c) {
                var tagsHtml = (c.tags || []).map(function (t) {
                    return '<span class="badge badge-brand">' + esc(t.name) + '</span>';
                }).join(' ') || '<span style="color:var(--ink-muted)">-</span>';
                var nextStatus = Number(c.status) === 1 ? 0 : 1;
                return '<tr>'
                    + '<td><code>' + esc(c.courseCode) + '</code></td>'
                    + '<td><strong>' + esc(c.title) + '</strong></td>'
                    + '<td>' + difficultyBadge(c.difficulty) + '</td>'
                    + '<td><div class="chip-list">' + tagsHtml + '</div></td>'
                    + '<td>' + c.chapterCount + ' 章 · ' + c.lessonCount + ' 课时 · ' + c.kpCount + ' 知识点</td>'
                    + '<td>' + (c.totalHours || 0) + ' 小时</td>'
                    + '<td>' + (Number(c.status) === 1 ? '<span class="badge badge-ok">启用</span>' : '<span class="badge badge-neutral">已下架</span>') + '</td>'
                    + '<td><div class="action-group">'
                    + '<button type="button" class="btn btn-primary btn-sm js-open-tree" data-id="' + c.id + '">章节与课时</button>'
                    + '<button type="button" class="btn btn-secondary btn-sm js-edit-course" data-id="' + c.id + '">编辑</button>'
                    + '<button type="button" class="btn btn-ghost btn-sm js-toggle-course" data-id="' + c.id + '" data-next="' + nextStatus + '">' + (nextStatus === 1 ? '上架' : '下架') + '</button>'
                    + '</div></td></tr>';
            }).join('');
            $('#course-tbody').html(rows);

            if (cache.selectedCourseId) {
                loadCourseTree(cache.selectedCourseId);
            }
        });
    }

    $(document).on('click', '.js-open-tree', function () {
        cache.selectedCourseId = Number($(this).data('id'));
        loadCourseTree(cache.selectedCourseId);
    });

    $(document).on('click', '.js-edit-course', function () {
        var id = Number($(this).data('id'));
        var c = cache.courses.find(function (x) { return x.id === id; });
        if (c) openCourseModal(c);
    });

    $(document).on('click', '.js-toggle-course', function () {
        var id = Number($(this).data('id'));
        var next = Number($(this).data('next'));
        PLPS.api({ url: '/api/admin/courses/' + id + '/status', method: 'PUT', data: { status: next } })
            .done(function () {
                PLPS.showToast(next === 1 ? '课程已上架' : '课程已下架', 'success');
                loadCourseRows();
            }).fail(function (m) { PLPS.showToast(m, 'error'); });
    });

    function openCourseModal(course) {
        var selectedTags = new Set((course && course.tags || []).map(function (t) { return t.id; }));
        var tagChecks = cache.tags.map(function (t) {
            return '<label class="check-item"><input type="checkbox" class="cm-tag" value="' + t.id + '"'
                + (selectedTags.has(t.id) ? ' checked' : '') + '> ' + esc(t.name) + '</label>';
        }).join('') || '<span style="color:var(--ink-muted)">暂无标签，可在「标签管理」中新增</span>';

        var body = '<div id="cm-err" class="alert alert-danger" style="display:none;"></div>'
            + '<div class="form-row">'
            + '<div class="form-group"><label class="form-label">课程编码 <span class="req">*</span></label>'
            + '<input id="cm-code" class="form-control" value="' + esc(course ? course.courseCode : '') + '"' + (course ? ' disabled' : '') + ' placeholder="如 JAVA-102"></div>'
            + '<div class="form-group"><label class="form-label">课程难度</label>'
            + '<select id="cm-diff" class="form-control"><option value="BEGINNER">入门</option><option value="INTERMEDIATE">进阶</option><option value="ADVANCED">高级</option></select></div>'
            + '</div>'
            + '<div class="form-group"><label class="form-label">课程名称 <span class="req">*</span></label>'
            + '<input id="cm-title" class="form-control" value="' + esc(course ? course.title : '') + '" placeholder="请输入课程名称"></div>'
            + '<div class="form-group"><label class="form-label">课程简介</label>'
            + '<textarea id="cm-desc" class="form-control" placeholder="简要介绍课程目标与核心内容">' + esc(course ? (course.description || '') : '') + '</textarea></div>'
            + '<div class="form-group"><label class="form-label">关联标签</label><div class="check-grid">' + tagChecks + '</div></div>';

        var footer = '<button type="button" id="dyn-modal-cancel" class="btn btn-secondary">取消</button>'
            + '<button type="button" id="cm-save" class="btn btn-primary">保存课程</button>';

        showModal(course ? '编辑课程' : '新增课程', body, footer, false);
        if (course) $('#cm-diff').val(course.difficulty);

        $('#cm-save').on('click', function () {
            var tagIds = [];
            $('.cm-tag:checked').each(function () { tagIds.push(Number($(this).val())); });
            var payload = {
                courseCode: $.trim($('#cm-code').val()),
                title: $.trim($('#cm-title').val()),
                description: $.trim($('#cm-desc').val()),
                difficulty: $('#cm-diff').val(),
                tagIds: tagIds
            };
            if (!payload.courseCode || !payload.title) {
                $('#cm-err').text('请填写课程编码和课程名称').show();
                return;
            }
            var req = course
                ? { url: '/api/admin/courses/' + course.id, method: 'PUT', data: payload }
                : { url: '/api/admin/courses', method: 'POST', data: payload };
            PLPS.api(req).done(function () {
                closeModal();
                PLPS.showToast(course ? '课程已更新' : '课程创建成功', 'success');
                refreshBaseCache().always(loadCourseRows);
            }).fail(function (m) { $('#cm-err').text(m).show(); });
        });
    }

    function loadCourseTree(courseId) {
        PLPS.api({ url: '/api/admin/courses/' + courseId + '/tree' }).done(function (tree) {
            var c = tree.course;
            var chapters = tree.chapters || [];
            var kps = tree.knowledgePoints || [];

            var chaptersHtml = chapters.map(function (ch) {
                var lessons = ch.lessons || [];
                var lessonsHtml = lessons.length ? lessons.map(function (l) {
                    return '<li class="tree-lesson-item">'
                        + '<div><strong>' + l.sortOrder + '. ' + esc(l.title) + '</strong> '
                        + '<span class="badge badge-brand">' + esc(l.kpName) + '</span> '
                        + '<span style="color:var(--ink-muted);font-size:12.5px;">' + l.estimatedMinutes + ' 分钟</span></div>'
                        + '<div class="action-group">'
                        + '<button type="button" class="btn btn-ghost btn-sm js-edit-lesson" data-course="' + c.id + '" data-chapter="' + ch.id + '" data-lesson=\'' + esc(JSON.stringify(l)) + '\'>编辑</button>'
                        + '<button type="button" class="btn btn-danger btn-sm js-del-lesson" data-id="' + l.id + '">删除</button>'
                        + '</div></li>';
                }).join('') : '<li class="tree-lesson-item" style="color:var(--ink-muted);">该章节暂无课时</li>';

                return '<div class="tree-chapter">'
                    + '<div class="tree-chapter-head">'
                    + '<div><strong>第 ' + ch.sortOrder + ' 章 · ' + esc(ch.title) + '</strong> '
                    + '<span style="color:var(--ink-muted);font-size:12.5px;">预计 ' + ch.estimatedHours + ' 小时</span></div>'
                    + '<div class="action-group">'
                    + '<button type="button" class="btn btn-primary btn-sm js-add-lesson" data-course="' + c.id + '" data-chapter="' + ch.id + '">+ 新增课时</button>'
                    + '<button type="button" class="btn btn-secondary btn-sm js-edit-chapter" data-ch=\'' + esc(JSON.stringify(ch)) + '\'>编辑章节</button>'
                    + '<button type="button" class="btn btn-danger btn-sm js-del-chapter" data-id="' + ch.id + '">删除章节</button>'
                    + '</div></div>'
                    + '<ul class="tree-lesson-list">' + lessonsHtml + '</ul></div>';
            }).join('') || '<div class="empty-state"><p>该课程暂未添加章节，请点击右上角「新增章节」。</p></div>';

            $('#course-tree-section').html(
                '<section class="panel">'
                + '<div class="panel-header">'
                + '<div><h2 class="panel-title">课程结构：《' + esc(c.title) + '》</h2>'
                + '<p class="panel-desc">按章节与课时编排课程内容，每个课时关联一个核心知识点。</p></div>'
                + '<div class="action-group">'
                + '<button type="button" id="btn-add-chapter" class="btn btn-primary">+ 新增章节</button>'
                + '<button type="button" id="btn-close-tree" class="btn btn-ghost">收起</button>'
                + '</div></div>'
                + chaptersHtml + '</section>'
            );

            $('#btn-close-tree').on('click', function () {
                cache.selectedCourseId = null;
                $('#course-tree-section').empty();
            });
            $('#btn-add-chapter').on('click', function () { openChapterModal(c.id, null); });
            $('.js-edit-chapter').on('click', function () {
                openChapterModal(c.id, JSON.parse($(this).attr('data-ch')));
            });
            $('.js-del-chapter').on('click', function () {
                var id = Number($(this).data('id'));
                if (!window.confirm('确认删除该章节吗？')) return;
                PLPS.api({ url: '/api/admin/chapters/' + id, method: 'DELETE' })
                    .done(function () { PLPS.showToast('章节已删除', 'success'); loadCourseRows(); })
                    .fail(function (m) { PLPS.showToast(m, 'error'); });
            });
            $('.js-add-lesson').on('click', function () {
                openLessonModal(c.id, Number($(this).data('chapter')), null, chapters, kps.length ? kps : cache.kps);
            });
            $('.js-edit-lesson').on('click', function () {
                var l = JSON.parse($(this).attr('data-lesson'));
                openLessonModal(c.id, l.chapterId, l, chapters, kps.length ? kps : cache.kps);
            });
            $('.js-del-lesson').on('click', function () {
                var id = Number($(this).data('id'));
                if (!window.confirm('确认删除该课时吗？')) return;
                PLPS.api({ url: '/api/admin/lessons/' + id, method: 'DELETE' })
                    .done(function () { PLPS.showToast('课时已删除', 'success'); refreshBaseCache().always(loadCourseRows); })
                    .fail(function (m) { PLPS.showToast(m, 'error'); });
            });
        });
    }

    function openChapterModal(courseId, chapter) {
        var body = '<div id="chm-err" class="alert alert-danger" style="display:none;"></div>'
            + '<div class="form-group"><label class="form-label">章节标题 <span class="req">*</span></label>'
            + '<input id="chm-title" class="form-control" value="' + esc(chapter ? chapter.title : '') + '"></div>'
            + '<div class="form-row">'
            + '<div class="form-group"><label class="form-label">排序号</label><input id="chm-order" type="number" min="1" class="form-control" value="' + (chapter ? chapter.sortOrder : 1) + '"></div>'
            + '<div class="form-group"><label class="form-label">预计学时（小时）</label><input id="chm-hours" type="number" step="0.5" min="0.5" class="form-control" value="' + (chapter ? chapter.estimatedHours : 1.5) + '"></div>'
            + '</div>';
        var footer = '<button type="button" id="dyn-modal-cancel" class="btn btn-secondary">取消</button>'
            + '<button type="button" id="chm-save" class="btn btn-primary">保存章节</button>';
        showModal(chapter ? '编辑章节' : '新增章节', body, footer, false);

        $('#chm-save').on('click', function () {
            var payload = {
                courseId: courseId,
                title: $.trim($('#chm-title').val()),
                sortOrder: Number($('#chm-order').val()) || 1,
                estimatedHours: Number($('#chm-hours').val()) || 1.0
            };
            if (!payload.title) { $('#chm-err').text('请填写章节标题').show(); return; }
            var req = chapter
                ? { url: '/api/admin/chapters/' + chapter.id, method: 'PUT', data: payload }
                : { url: '/api/admin/chapters', method: 'POST', data: payload };
            PLPS.api(req).done(function () {
                closeModal();
                PLPS.showToast('章节保存成功', 'success');
                loadCourseRows();
            }).fail(function (m) { $('#chm-err').text(m).show(); });
        });
    }

    function openLessonModal(courseId, chapterId, lesson, chapters, kps) {
        var chOpts = chapters.map(function (ch) {
            return '<option value="' + ch.id + '"' + (ch.id === chapterId ? ' selected' : '') + '>' + esc(ch.title) + '</option>';
        }).join('');
        var kpOpts = kps.map(function (kp) {
            return '<option value="' + kp.id + '"' + (lesson && lesson.kpId === kp.id ? ' selected' : '') + '>' + esc(kp.name) + ' (' + esc(kp.kpCode) + ')</option>';
        }).join('');

        var body = '<div id="lm-err" class="alert alert-danger" style="display:none;"></div>'
            + '<div class="form-group"><label class="form-label">课时标题 <span class="req">*</span></label>'
            + '<input id="lm-title" class="form-control" value="' + esc(lesson ? lesson.title : '') + '"></div>'
            + '<div class="form-row">'
            + '<div class="form-group"><label class="form-label">所属章节</label><select id="lm-chapter" class="form-control">' + chOpts + '</select></div>'
            + '<div class="form-group"><label class="form-label">核心知识点 <span class="req">*</span></label><select id="lm-kp" class="form-control">' + kpOpts + '</select></div>'
            + '</div>'
            + '<div class="form-row">'
            + '<div class="form-group"><label class="form-label">排序号</label><input id="lm-order" type="number" min="1" class="form-control" value="' + (lesson ? lesson.sortOrder : 1) + '"></div>'
            + '<div class="form-group"><label class="form-label">预计时长（分钟）</label><input id="lm-min" type="number" min="5" class="form-control" value="' + (lesson ? lesson.estimatedMinutes : 45) + '"></div>'
            + '</div>';
        var footer = '<button type="button" id="dyn-modal-cancel" class="btn btn-secondary">取消</button>'
            + '<button type="button" id="lm-save" class="btn btn-primary">保存课时</button>';
        showModal(lesson ? '编辑课时' : '新增课时', body, footer, false);

        $('#lm-save').on('click', function () {
            var payload = {
                courseId: courseId,
                chapterId: Number($('#lm-chapter').val()),
                kpId: Number($('#lm-kp').val()),
                title: $.trim($('#lm-title').val()),
                sortOrder: Number($('#lm-order').val()) || 1,
                estimatedMinutes: Number($('#lm-min').val()) || 30
            };
            if (!payload.title || !payload.kpId) { $('#lm-err').text('请填写课时标题并选择关联知识点').show(); return; }
            var req = lesson
                ? { url: '/api/admin/lessons/' + lesson.id, method: 'PUT', data: payload }
                : { url: '/api/admin/lessons', method: 'POST', data: payload };
            PLPS.api(req).done(function () {
                closeModal();
                PLPS.showToast('课时保存成功', 'success');
                refreshBaseCache().always(loadCourseRows);
            }).fail(function (m) { $('#lm-err').text(m).show(); });
        });
    }

    /* ==================== Tab 2: 知识点与先修关系 ==================== */
    function renderKpsTab() {
        var courseOpts = '<option value="">全部课程</option>' + cache.courses.map(function (c) {
            return '<option value="' + c.id + '">' + esc(c.title) + '</option>';
        }).join('');
        $('#content-tab-panel').html(
            '<section class="panel">'
            + '<div class="panel-header"><div><h2 class="panel-title">知识点与先修依赖</h2>'
            + '<p class="panel-desc">维护各课程的核心知识点、标签与前置先修关系，确保学习路径遵循合理先修顺序。</p></div>'
            + '<button type="button" id="btn-new-kp" class="btn btn-primary">+ 新增知识点</button></div>'
            + '<div class="toolbar"><div class="toolbar-filters">'
            + '<select id="kpf-course" class="form-control">' + courseOpts + '</select>'
            + '<input id="kpf-keyword" class="form-control" placeholder="搜索知识点名称或编码">'
            + '<button type="button" id="btn-filter-kps" class="btn btn-secondary">筛选</button>'
            + '</div></div>'
            + '<div class="table-wrap"><table class="data-table"><thead><tr>'
            + '<th>编码</th><th>知识点名称</th><th>所属课程</th><th>难度</th><th>先修知识点</th><th>标签</th><th>操作</th>'
            + '</tr></thead><tbody id="kp-tbody"></tbody></table></div></section>'
        );
        loadKpRows();
        $('#btn-filter-kps').on('click', loadKpRows);
        $('#btn-new-kp').on('click', function () { openKpModal(null); });
    }

    function loadKpRows() {
        var params = {};
        if ($('#kpf-course').val()) params.courseId = $('#kpf-course').val();
        if ($.trim($('#kpf-keyword').val())) params.keyword = $.trim($('#kpf-keyword').val());
        PLPS.api({ url: '/api/admin/knowledge-points', data: params }).done(function (list) {
            var rows = list.map(function (kp) {
                var pres = (kp.prerequisites || []).map(function (p) {
                    return '<span class="badge badge-neutral">' + esc(p.name) + '</span>';
                }).join(' ') || '<span style="color:var(--ink-muted)">无</span>';
                var tags = (kp.tags || []).map(function (t) {
                    return '<span class="badge badge-brand">' + esc(t.name) + '</span>';
                }).join(' ') || '<span style="color:var(--ink-muted)">-</span>';
                return '<tr>'
                    + '<td><code>' + esc(kp.kpCode) + '</code></td>'
                    + '<td><strong>' + esc(kp.name) + '</strong></td>'
                    + '<td>' + esc(kp.courseTitle) + '</td>'
                    + '<td>' + difficultyBadge(kp.difficulty) + '</td>'
                    + '<td><div class="chip-list">' + pres + '</div></td>'
                    + '<td><div class="chip-list">' + tags + '</div></td>'
                    + '<td><div class="action-group">'
                    + '<button type="button" class="btn btn-secondary btn-sm js-edit-kp" data-kp=\'' + esc(JSON.stringify(kp)) + '\'>编辑</button>'
                    + '<button type="button" class="btn btn-danger btn-sm js-del-kp" data-id="' + kp.id + '">删除</button>'
                    + '</div></td></tr>';
            }).join('') || '<tr><td colspan="7" style="text-align:center;color:var(--ink-muted);padding:26px;">暂无知识点</td></tr>';
            $('#kp-tbody').html(rows);
        });
    }

    $(document).on('click', '.js-edit-kp', function () {
        openKpModal(JSON.parse($(this).attr('data-kp')));
    });

    $(document).on('click', '.js-del-kp', function () {
        var id = Number($(this).data('id'));
        if (!window.confirm('确认删除该知识点吗？')) return;
        PLPS.api({ url: '/api/admin/knowledge-points/' + id, method: 'DELETE' })
            .done(function () { PLPS.showToast('知识点已删除', 'success'); refreshBaseCache().always(loadKpRows); })
            .fail(function (m) { PLPS.showToast(m, 'error'); });
    });

    function openKpModal(kp) {
        var courseOpts = cache.courses.map(function (c) {
            return '<option value="' + c.id + '"' + (kp && kp.courseId === c.id ? ' selected' : '') + '>' + esc(c.title) + '</option>';
        }).join('');
        var preIds = new Set((kp && kp.prerequisites || []).map(function (p) { return p.id; }));
        var preChecks = cache.kps.filter(function (x) { return !kp || x.id !== kp.id; }).map(function (x) {
            return '<label class="check-item"><input type="checkbox" class="kpm-pre" value="' + x.id + '"'
                + (preIds.has(x.id) ? ' checked' : '') + '> ' + esc(x.name) + '</label>';
        }).join('') || '<span style="color:var(--ink-muted)">暂无可选先修知识点</span>';

        var tagIds = new Set((kp && kp.tags || []).map(function (t) { return t.id; }));
        var tagChecks = cache.tags.map(function (t) {
            return '<label class="check-item"><input type="checkbox" class="kpm-tag" value="' + t.id + '"'
                + (tagIds.has(t.id) ? ' checked' : '') + '> ' + esc(t.name) + '</label>';
        }).join('');

        var body = '<div id="kpm-err" class="alert alert-danger" style="display:none;"></div>'
            + '<div class="form-row">'
            + '<div class="form-group"><label class="form-label">知识点编码 <span class="req">*</span></label>'
            + '<input id="kpm-code" class="form-control" value="' + esc(kp ? kp.kpCode : '') + '"' + (kp ? ' disabled' : '') + ' placeholder="如 KP-SPRING-AOP"></div>'
            + '<div class="form-group"><label class="form-label">所属课程 <span class="req">*</span></label><select id="kpm-course" class="form-control">' + courseOpts + '</select></div>'
            + '</div>'
            + '<div class="form-row">'
            + '<div class="form-group"><label class="form-label">知识点名称 <span class="req">*</span></label>'
            + '<input id="kpm-name" class="form-control" value="' + esc(kp ? kp.name : '') + '"></div>'
            + '<div class="form-group"><label class="form-label">难度</label>'
            + '<select id="kpm-diff" class="form-control"><option value="BEGINNER">入门</option><option value="INTERMEDIATE">进阶</option><option value="ADVANCED">高级</option></select></div>'
            + '</div>'
            + '<div class="form-group"><label class="form-label">说明</label><textarea id="kpm-desc" class="form-control">' + esc(kp ? (kp.description || '') : '') + '</textarea></div>'
            + '<div class="form-group"><label class="form-label">先修知识点（勾选需先掌握的前置知识点）</label><div class="check-grid">' + preChecks + '</div></div>'
            + '<div class="form-group"><label class="form-label">标签</label><div class="check-grid">' + tagChecks + '</div></div>';
        var footer = '<button type="button" id="dyn-modal-cancel" class="btn btn-secondary">取消</button>'
            + '<button type="button" id="kpm-save" class="btn btn-primary">保存知识点</button>';
        showModal(kp ? '编辑知识点' : '新增知识点', body, footer, true);
        if (kp) $('#kpm-diff').val(kp.difficulty);

        $('#kpm-save').on('click', function () {
            var prereqIds = [];
            $('.kpm-pre:checked').each(function () { prereqIds.push(Number($(this).val())); });
            var tags = [];
            $('.kpm-tag:checked').each(function () { tags.push(Number($(this).val())); });
            var payload = {
                kpCode: $.trim($('#kpm-code').val()),
                courseId: Number($('#kpm-course').val()),
                name: $.trim($('#kpm-name').val()),
                description: $.trim($('#kpm-desc').val()),
                difficulty: $('#kpm-diff').val(),
                prerequisiteKpIds: prereqIds,
                tagIds: tags
            };
            if (!payload.kpCode || !payload.name) { $('#kpm-err').text('请填写知识点编码和名称').show(); return; }
            var req = kp
                ? { url: '/api/admin/knowledge-points/' + kp.id, method: 'PUT', data: payload }
                : { url: '/api/admin/knowledge-points', method: 'POST', data: payload };
            PLPS.api(req).done(function () {
                closeModal();
                PLPS.showToast('知识点保存成功', 'success');
                refreshBaseCache().always(loadKpRows);
            }).fail(function (m) { $('#kpm-err').text(m).show(); });
        });
    }

    /* ==================== Tab 3: 学习资源 ==================== */
    function renderResourcesTab() {
        var kpOpts = '<option value="">全部知识点</option>' + cache.kps.map(function (k) {
            return '<option value="' + k.id + '">' + esc(k.name) + '</option>';
        }).join('');
        $('#content-tab-panel').html(
            '<section class="panel">'
            + '<div class="panel-header"><div><h2 class="panel-title">学习资源库</h2>'
            + '<p class="panel-desc">上传视频、文档或题库资料，并关联至对应知识点与课时。</p></div>'
            + '<div class="action-group">'
            + '<button type="button" id="btn-upload-res" class="btn btn-primary">+ 上传本地资源</button>'
            + '<button type="button" id="btn-link-res" class="btn btn-secondary">+ 添加外部链接</button>'
            + '</div></div>'
            + '<div class="toolbar"><div class="toolbar-filters">'
            + '<select id="rf-kp" class="form-control">' + kpOpts + '</select>'
            + '<select id="rf-type" class="form-control"><option value="">全部类型</option><option value="VIDEO">视频</option><option value="DOCUMENT">文档</option><option value="QUESTION_BANK">题库资料</option></select>'
            + '<button type="button" id="btn-filter-res" class="btn btn-secondary">筛选</button>'
            + '</div></div>'
            + '<div class="table-wrap"><table class="data-table"><thead><tr>'
            + '<th>资源标题</th><th>类型</th><th>关联知识点</th><th>关联课时</th><th>地址</th><th>操作</th>'
            + '</tr></thead><tbody id="res-tbody"></tbody></table></div></section>'
        );
        loadResourceRows();
        $('#btn-filter-res').on('click', loadResourceRows);
        $('#btn-upload-res').on('click', openUploadResourceModal);
        $('#btn-link-res').on('click', openLinkResourceModal);
    }

    function loadResourceRows() {
        var params = {};
        if ($('#rf-kp').val()) params.kpId = $('#rf-kp').val();
        if ($('#rf-type').val()) params.resourceType = $('#rf-type').val();
        PLPS.api({ url: '/api/admin/resources', data: params }).done(function (list) {
            var rows = list.map(function (r) {
                return '<tr>'
                    + '<td><strong>' + esc(r.title) + '</strong></td>'
                    + '<td><span class="badge badge-info">' + esc(resourceTypeLabel(r.resourceType)) + '</span></td>'
                    + '<td>' + esc(r.kpName) + '</td>'
                    + '<td>' + esc(r.lessonTitle || '-') + '</td>'
                    + '<td><a href="' + esc(r.resourceUrl) + '" target="_blank" rel="noopener">查看 / 下载</a></td>'
                    + '<td><button type="button" class="btn btn-danger btn-sm js-del-res" data-id="' + r.id + '">删除</button></td>'
                    + '</tr>';
            }).join('') || '<tr><td colspan="6" style="text-align:center;color:var(--ink-muted);padding:26px;">暂无学习资源</td></tr>';
            $('#res-tbody').html(rows);
        });
    }

    $(document).on('click', '.js-del-res', function () {
        var id = Number($(this).data('id'));
        if (!window.confirm('确认删除该学习资源吗？')) return;
        PLPS.api({ url: '/api/admin/resources/' + id, method: 'DELETE' })
            .done(function () { PLPS.showToast('资源已删除', 'success'); loadResourceRows(); })
            .fail(function (m) { PLPS.showToast(m, 'error'); });
    });

    function openUploadResourceModal() {
        var kpOpts = cache.kps.map(function (k) { return '<option value="' + k.id + '">' + esc(k.name) + '</option>'; }).join('');
        var lOpts = '<option value="">不限定具体课时</option>' + cache.lessons.map(function (l) {
            return '<option value="' + l.id + '">' + esc(l.title) + '</option>';
        }).join('');
        var body = '<div id="rm-err" class="alert alert-danger" style="display:none;"></div>'
            + '<div class="form-group"><label class="form-label">资源标题</label><input id="rm-title" class="form-control" placeholder="留空则默认使用文件名"></div>'
            + '<div class="form-row">'
            + '<div class="form-group"><label class="form-label">资源类型</label><select id="rm-type" class="form-control"><option value="DOCUMENT">文档</option><option value="VIDEO">视频</option><option value="QUESTION_BANK">题库资料</option></select></div>'
            + '<div class="form-group"><label class="form-label">关联知识点 <span class="req">*</span></label><select id="rm-kp" class="form-control">' + kpOpts + '</select></div>'
            + '</div>'
            + '<div class="form-group"><label class="form-label">关联课时（选填）</label><select id="rm-lesson" class="form-control">' + lOpts + '</select></div>'
            + '<div class="form-group"><label class="form-label">选择文件 <span class="req">*</span></label><input id="rm-file" type="file" class="form-control" style="padding-top:6px;"></div>';
        var footer = '<button type="button" id="dyn-modal-cancel" class="btn btn-secondary">取消</button>'
            + '<button type="button" id="rm-upload-btn" class="btn btn-primary">上传资源</button>';
        showModal('上传学习资源', body, footer, false);

        $('#rm-upload-btn').on('click', function () {
            var fileInput = $('#rm-file')[0];
            if (!fileInput.files || !fileInput.files.length) {
                $('#rm-err').text('请选择要上传的文件').show();
                return;
            }
            var fd = new FormData();
            fd.append('file', fileInput.files[0]);
            fd.append('kpId', $('#rm-kp').val());
            if ($('#rm-lesson').val()) fd.append('lessonId', $('#rm-lesson').val());
            fd.append('resourceType', $('#rm-type').val());
            fd.append('title', $.trim($('#rm-title').val()));

            $.ajax({ url: '/api/admin/resources/upload', method: 'POST', data: fd, processData: false, contentType: false })
                .done(function (res) {
                    if (res && res.code === 200) {
                        closeModal();
                        PLPS.showToast('资源上传成功', 'success');
                        loadResourceRows();
                    } else {
                        $('#rm-err').text((res && res.message) || '上传失败').show();
                    }
                }).fail(function (xhr) {
                    $('#rm-err').text((xhr.responseJSON && xhr.responseJSON.message) || '上传失败').show();
                });
        });
    }

    function openLinkResourceModal() {
        var kpOpts = cache.kps.map(function (k) { return '<option value="' + k.id + '">' + esc(k.name) + '</option>'; }).join('');
        var lOpts = '<option value="">不限定具体课时</option>' + cache.lessons.map(function (l) {
            return '<option value="' + l.id + '">' + esc(l.title) + '</option>';
        }).join('');
        var body = '<div id="rlm-err" class="alert alert-danger" style="display:none;"></div>'
            + '<div class="form-group"><label class="form-label">资源标题 <span class="req">*</span></label><input id="rlm-title" class="form-control"></div>'
            + '<div class="form-row">'
            + '<div class="form-group"><label class="form-label">资源类型</label><select id="rlm-type" class="form-control"><option value="DOCUMENT">文档</option><option value="VIDEO">视频</option><option value="QUESTION_BANK">题库资料</option></select></div>'
            + '<div class="form-group"><label class="form-label">关联知识点 <span class="req">*</span></label><select id="rlm-kp" class="form-control">' + kpOpts + '</select></div>'
            + '</div>'
            + '<div class="form-group"><label class="form-label">关联课时（选填）</label><select id="rlm-lesson" class="form-control">' + lOpts + '</select></div>'
            + '<div class="form-group"><label class="form-label">资源链接 URL <span class="req">*</span></label><input id="rlm-url" class="form-control" placeholder="https://..."></div>';
        var footer = '<button type="button" id="dyn-modal-cancel" class="btn btn-secondary">取消</button>'
            + '<button type="button" id="rlm-save" class="btn btn-primary">保存资源</button>';
        showModal('添加外部学习资源', body, footer, false);

        $('#rlm-save').on('click', function () {
            var payload = {
                title: $.trim($('#rlm-title').val()),
                resourceType: $('#rlm-type').val(),
                kpId: Number($('#rlm-kp').val()),
                lessonId: $('#rlm-lesson').val() ? Number($('#rlm-lesson').val()) : null,
                resourceUrl: $.trim($('#rlm-url').val())
            };
            if (!payload.title || !payload.resourceUrl) { $('#rlm-err').text('请填写资源标题和链接').show(); return; }
            PLPS.api({ url: '/api/admin/resources', method: 'POST', data: payload })
                .done(function () { closeModal(); PLPS.showToast('学习资源已添加', 'success'); loadResourceRows(); })
                .fail(function (m) { $('#rlm-err').text(m).show(); });
        });
    }

    /* ==================== Tab 4: 题库管理 ==================== */
    function renderQuestionsTab() {
        var kpOpts = '<option value="">全部知识点</option>' + cache.kps.map(function (k) {
            return '<option value="' + k.id + '">' + esc(k.name) + '</option>';
        }).join('');
        $('#content-tab-panel').html(
            '<section class="panel">'
            + '<div class="panel-header"><div><h2 class="panel-title">题库管理</h2>'
            + '<p class="panel-desc">维护单选题、多选题与填空题，用于入学测评、课时测验与阶段测评自动判分。</p></div>'
            + '<button type="button" id="btn-new-q" class="btn btn-primary">+ 新增题目</button></div>'
            + '<div class="toolbar"><div class="toolbar-filters">'
            + '<select id="qf-kp" class="form-control">' + kpOpts + '</select>'
            + '<select id="qf-type" class="form-control"><option value="">全部题型</option><option value="SINGLE_CHOICE">单选题</option><option value="MULTI_CHOICE">多选题</option><option value="FILL_BLANK">填空题</option></select>'
            + '<select id="qf-scope" class="form-control"><option value="">全部用途</option><option value="ENTRANCE">入学测评</option><option value="QUIZ">课时测验</option><option value="STAGE">阶段测评</option><option value="ALL">通用</option></select>'
            + '<input id="qf-keyword" class="form-control" placeholder="搜索题干关键字">'
            + '<button type="button" id="btn-filter-q" class="btn btn-secondary">筛选</button>'
            + '</div></div>'
            + '<div class="table-wrap"><table class="data-table"><thead><tr>'
            + '<th>ID</th><th>知识点</th><th>题型</th><th>题干摘要</th><th>答案</th><th>分值</th><th>用途</th><th>状态</th><th>操作</th>'
            + '</tr></thead><tbody id="q-tbody"></tbody></table></div></section>'
        );
        loadQuestionRows();
        $('#btn-filter-q').on('click', loadQuestionRows);
        $('#btn-new-q').on('click', function () { openQuestionModal(null); });
    }

    function loadQuestionRows() {
        var params = {};
        if ($('#qf-kp').val()) params.kpId = $('#qf-kp').val();
        if ($('#qf-type').val()) params.questionType = $('#qf-type').val();
        if ($('#qf-scope').val()) params.usageScope = $('#qf-scope').val();
        if ($.trim($('#qf-keyword').val())) params.keyword = $.trim($('#qf-keyword').val());

        PLPS.api({ url: '/api/admin/questions', data: params }).done(function (list) {
            var rows = list.map(function (q) {
                var shortStem = q.stem.length > 42 ? q.stem.substring(0, 42) + '…' : q.stem;
                return '<tr>'
                    + '<td>' + q.id + '</td>'
                    + '<td>' + esc(q.kpName) + '</td>'
                    + '<td><span class="badge badge-info">' + esc(questionTypeLabel(q.questionType)) + '</span></td>'
                    + '<td title="' + esc(q.stem) + '">' + esc(shortStem) + '</td>'
                    + '<td><code>' + esc(q.correctAnswer) + '</code></td>'
                    + '<td>' + q.score + '</td>'
                    + '<td>' + esc(scopeLabel(q.usageScope)) + '</td>'
                    + '<td>' + PLPS.statusBadge(q.status) + '</td>'
                    + '<td><div class="action-group">'
                    + '<button type="button" class="btn btn-secondary btn-sm js-edit-q" data-q=\'' + esc(JSON.stringify(q)) + '\'>编辑</button>'
                    + '<button type="button" class="btn btn-danger btn-sm js-del-q" data-id="' + q.id + '">删除</button>'
                    + '</div></td></tr>';
            }).join('') || '<tr><td colspan="9" style="text-align:center;color:var(--ink-muted);padding:26px;">暂无题目</td></tr>';
            $('#q-tbody').html(rows);
        });
    }

    $(document).on('click', '.js-edit-q', function () {
        openQuestionModal(JSON.parse($(this).attr('data-q')));
    });

    $(document).on('click', '.js-del-q', function () {
        var id = Number($(this).data('id'));
        if (!window.confirm('确认删除该题目吗？')) return;
        PLPS.api({ url: '/api/admin/questions/' + id, method: 'DELETE' })
            .done(function () { PLPS.showToast('题目已删除', 'success'); loadQuestionRows(); })
            .fail(function (m) { PLPS.showToast(m, 'error'); });
    });

    function openQuestionModal(q) {
        var kpOpts = cache.kps.map(function (k) {
            return '<option value="' + k.id + '"' + (q && q.kpId === k.id ? ' selected' : '') + '>' + esc(k.name) + '</option>';
        }).join('');
        var optsText = (q && q.options || []).join('\n');
        var body = '<div id="qm-err" class="alert alert-danger" style="display:none;"></div>'
            + '<div class="form-row">'
            + '<div class="form-group"><label class="form-label">所属知识点 <span class="req">*</span></label><select id="qm-kp" class="form-control">' + kpOpts + '</select></div>'
            + '<div class="form-group"><label class="form-label">题型</label><select id="qm-type" class="form-control"><option value="SINGLE_CHOICE">单选题</option><option value="MULTI_CHOICE">多选题</option><option value="FILL_BLANK">填空题</option></select></div>'
            + '</div>'
            + '<div class="form-group"><label class="form-label">题干内容 <span class="req">*</span></label><textarea id="qm-stem" class="form-control">' + esc(q ? q.stem : '') + '</textarea></div>'
            + '<div id="qm-opts-wrap" class="form-group"><label class="form-label">选项列表（每行一个选项，如 A. 选项内容）</label>'
            + '<textarea id="qm-opts" class="form-control" placeholder="A. 选项一&#10;B. 选项二&#10;C. 选项三&#10;D. 选项四">' + esc(optsText) + '</textarea></div>'
            + '<div class="form-row">'
            + '<div class="form-group"><label class="form-label">标准答案 <span class="req">*</span></label>'
            + '<input id="qm-ans" class="form-control" value="' + esc(q ? q.correctAnswer : '') + '" placeholder="单选填 B，多选填 A,B,C，填空可用 | 分隔等价答案"></div>'
            + '<div class="form-group"><label class="form-label">分值</label><input id="qm-score" type="number" step="0.5" min="1" class="form-control" value="' + (q ? q.score : 10) + '"></div>'
            + '</div>'
            + '<div class="form-row">'
            + '<div class="form-group"><label class="form-label">难度</label><select id="qm-diff" class="form-control"><option value="EASY">简单</option><option value="MEDIUM">中等</option><option value="HARD">困难</option></select></div>'
            + '<div class="form-group"><label class="form-label">适用用途</label><select id="qm-scope" class="form-control"><option value="ALL">通用</option><option value="ENTRANCE">入学测评</option><option value="QUIZ">课时测验</option><option value="STAGE">阶段测评</option></select></div>'
            + '</div>';
        var footer = '<button type="button" id="dyn-modal-cancel" class="btn btn-secondary">取消</button>'
            + '<button type="button" id="qm-save" class="btn btn-primary">保存题目</button>';
        showModal(q ? '编辑题目' : '新增题目', body, footer, true);

        if (q) {
            $('#qm-type').val(q.questionType);
            $('#qm-diff').val(q.difficulty);
            $('#qm-scope').val(q.usageScope);
        }
        function toggleOpts() { $('#qm-opts-wrap').toggle($('#qm-type').val() !== 'FILL_BLANK'); }
        $('#qm-type').on('change', toggleOpts);
        toggleOpts();

        $('#qm-save').on('click', function () {
            var type = $('#qm-type').val();
            var options = type === 'FILL_BLANK' ? [] : $('#qm-opts').val().split('\n').map(function (s) { return $.trim(s); }).filter(Boolean);
            var payload = {
                kpId: Number($('#qm-kp').val()),
                questionType: type,
                stem: $.trim($('#qm-stem').val()),
                options: options,
                correctAnswer: $.trim($('#qm-ans').val()),
                score: Number($('#qm-score').val()) || 10,
                difficulty: $('#qm-diff').val(),
                usageScope: $('#qm-scope').val(),
                status: q ? q.status : 1
            };
            if (!payload.stem || !payload.correctAnswer) { $('#qm-err').text('请填写题干和标准答案').show(); return; }
            var req = q
                ? { url: '/api/admin/questions/' + q.id, method: 'PUT', data: payload }
                : { url: '/api/admin/questions', method: 'POST', data: payload };
            PLPS.api(req).done(function () {
                closeModal();
                PLPS.showToast('题目保存成功', 'success');
                loadQuestionRows();
            }).fail(function (m) { $('#qm-err').text(m).show(); });
        });
    }

    /* ==================== Tab 5: 路径模板库 ==================== */
    function renderTemplatesTab() {
        $('#content-tab-panel').html(
            '<section class="panel">'
            + '<div class="panel-header"><div><h2 class="panel-title">路径模板库</h2>'
            + '<p class="panel-desc">预设面向不同学员群体的通用学习路径模板，支持快速派生与二次编辑。</p></div>'
            + '<button type="button" id="btn-new-tpl" class="btn btn-primary">+ 新增路径模板</button></div>'
            + '<div class="table-wrap"><table class="data-table"><thead><tr>'
            + '<th>模板名称</th><th>适用学员群体</th><th>阶段 / 学习项</th><th>预计总学时</th><th>状态</th><th>操作</th>'
            + '</tr></thead><tbody id="tpl-tbody"></tbody></table></div></section>'
        );
        loadTemplateRows();
        $('#btn-new-tpl').on('click', function () { openTemplateModal(null); });
    }

    function loadTemplateRows() {
        PLPS.api({ url: '/api/admin/templates' }).done(function (list) {
            var rows = list.map(function (t) {
                return '<tr>'
                    + '<td><strong>' + esc(t.templateName) + '</strong></td>'
                    + '<td>' + esc(t.targetAudience || '-') + '</td>'
                    + '<td>' + t.stageCount + ' 阶段 · ' + t.itemCount + ' 项</td>'
                    + '<td>' + (t.totalHours || 0) + ' 小时</td>'
                    + '<td>' + PLPS.statusBadge(t.status) + '</td>'
                    + '<td><div class="action-group">'
                    + '<button type="button" class="btn btn-secondary btn-sm js-edit-tpl" data-id="' + t.id + '">配置明细</button>'
                    + '<button type="button" class="btn btn-danger btn-sm js-del-tpl" data-id="' + t.id + '">删除</button>'
                    + '</div></td></tr>';
            }).join('') || '<tr><td colspan="6" style="text-align:center;color:var(--ink-muted);padding:26px;">暂无路径模板</td></tr>';
            $('#tpl-tbody').html(rows);
        });
    }

    $(document).on('click', '.js-edit-tpl', function () {
        var id = Number($(this).data('id'));
        PLPS.api({ url: '/api/admin/templates/' + id }).done(openTemplateModal);
    });

    $(document).on('click', '.js-del-tpl', function () {
        var id = Number($(this).data('id'));
        if (!window.confirm('确认删除该路径模板吗？')) return;
        PLPS.api({ url: '/api/admin/templates/' + id, method: 'DELETE' })
            .done(function () { PLPS.showToast('路径模板已删除', 'success'); loadTemplateRows(); })
            .fail(function (m) { PLPS.showToast(m, 'error'); });
    });

    function buildTplItemRowHtml(item) {
        var cOpts = cache.courses.map(function (c) {
            return '<option value="' + c.id + '"' + (item && item.courseId === c.id ? ' selected' : '') + '>' + esc(c.title) + '</option>';
        }).join('');
        var kOpts = cache.kps.map(function (k) {
            return '<option value="' + k.id + '"' + (item && item.kpId === k.id ? ' selected' : '') + '>' + esc(k.name) + '</option>';
        }).join('');
        return '<div class="tpl-item-row">'
            + '<input type="number" min="1" class="form-control ti-stage" value="' + (item ? item.stageNo : 1) + '" title="阶段号">'
            + '<input type="text" class="form-control ti-sname" value="' + esc(item ? item.stageName : '第一阶段') + '" placeholder="阶段名称">'
            + '<select class="form-control ti-course">' + cOpts + '</select>'
            + '<select class="form-control ti-kp">' + kOpts + '</select>'
            + '<input type="number" min="5" class="form-control ti-min" value="' + (item ? item.estimatedMinutes : 45) + '" title="预计分钟">'
            + '<button type="button" class="btn btn-danger btn-sm js-rm-ti">删</button>'
            + '</div>';
    }

    function openTemplateModal(detail) {
        var tpl = detail ? detail.template : null;
        var items = detail ? (detail.items || []) : [];
        var rowsHtml = items.map(buildTplItemRowHtml).join('') || buildTplItemRowHtml(null);

        var body = '<div id="tm-err" class="alert alert-danger" style="display:none;"></div>'
            + '<div class="form-row">'
            + '<div class="form-group"><label class="form-label">模板名称 <span class="req">*</span></label><input id="tm-name" class="form-control" value="' + esc(tpl ? tpl.templateName : '') + '"></div>'
            + '<div class="form-group"><label class="form-label">适用学员群体</label><input id="tm-aud" class="form-control" value="' + esc(tpl ? (tpl.targetAudience || '') : '') + '"></div>'
            + '</div>'
            + '<div class="form-group"><label class="form-label">模板说明</label><textarea id="tm-desc" class="form-control">' + esc(tpl ? (tpl.description || '') : '') + '</textarea></div>'
            + '<div class="form-group">'
            + '<div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">'
            + '<label class="form-label" style="margin:0;">阶段学习项（阶段号 / 阶段名 / 课程 / 知识点 / 分钟）</label>'
            + '<button type="button" id="tm-add-row" class="btn btn-secondary btn-sm">+ 添加学习项</button></div>'
            + '<div id="tm-items-box">' + rowsHtml + '</div></div>';
        var footer = '<button type="button" id="dyn-modal-cancel" class="btn btn-secondary">取消</button>'
            + '<button type="button" id="tm-save" class="btn btn-primary">保存模板</button>';
        showModal(tpl ? '编辑路径模板' : '新增路径模板', body, footer, true);

        $('#tm-add-row').on('click', function () {
            $('#tm-items-box').append(buildTplItemRowHtml(null));
        });
        $('#tm-items-box').on('click', '.js-rm-ti', function () {
            $(this).closest('.tpl-item-row').remove();
        });

        $('#tm-save').on('click', function () {
            var collected = [];
            $('#tm-items-box .tpl-item-row').each(function (idx) {
                collected.push({
                    stageNo: Number($(this).find('.ti-stage').val()) || 1,
                    stageName: $.trim($(this).find('.ti-sname').val()) || '第一阶段',
                    courseId: Number($(this).find('.ti-course').val()),
                    kpId: Number($(this).find('.ti-kp').val()),
                    sortOrder: idx + 1,
                    estimatedMinutes: Number($(this).find('.ti-min').val()) || 45
                });
            });
            var payload = {
                templateName: $.trim($('#tm-name').val()),
                targetAudience: $.trim($('#tm-aud').val()),
                description: $.trim($('#tm-desc').val()),
                status: tpl ? tpl.status : 1,
                items: collected
            };
            if (!payload.templateName) { $('#tm-err').text('请填写模板名称').show(); return; }
            var req = tpl
                ? { url: '/api/admin/templates/' + tpl.id, method: 'PUT', data: payload }
                : { url: '/api/admin/templates', method: 'POST', data: payload };
            PLPS.api(req).done(function () {
                closeModal();
                PLPS.showToast('路径模板保存成功', 'success');
                loadTemplateRows();
            }).fail(function (m) { $('#tm-err').text(m).show(); });
        });
    }

    /* ==================== Tab 6: 标签管理 ==================== */
    function renderTagsTab() {
        $('#content-tab-panel').html(
            '<section class="panel">'
            + '<div class="panel-header"><div><h2 class="panel-title">内容标签管理</h2>'
            + '<p class="panel-desc">为课程与知识点维护分类标签，便于按技能、认证或主题快速检索。</p></div></div>'
            + '<div class="toolbar"><div class="toolbar-filters">'
            + '<input id="nt-name" class="form-control" placeholder="输入新标签名称">'
            + '<select id="nt-cat" class="form-control"><option value="SKILL">技能</option><option value="CERT">认证</option><option value="TOPIC">主题</option><option value="GENERAL">通用</option></select>'
            + '<button type="button" id="btn-create-tag" class="btn btn-primary">+ 新增标签</button>'
            + '</div></div>'
            + '<div class="table-wrap"><table class="data-table"><thead><tr>'
            + '<th>ID</th><th>标签名称</th><th>分类</th><th>操作</th>'
            + '</tr></thead><tbody id="tag-tbody"></tbody></table></div></section>'
        );
        loadTagRows();
        $('#btn-create-tag').on('click', function () {
            var name = $.trim($('#nt-name').val());
            if (!name) { PLPS.showToast('请输入标签名称', 'error'); return; }
            PLPS.api({ url: '/api/admin/tags', method: 'POST', data: { name: name, category: $('#nt-cat').val() } })
                .done(function () {
                    $('#nt-name').val('');
                    PLPS.showToast('标签创建成功', 'success');
                    refreshBaseCache().always(loadTagRows);
                }).fail(function (m) { PLPS.showToast(m, 'error'); });
        });
    }

    function loadTagRows() {
        PLPS.api({ url: '/api/admin/tags' }).done(function (list) {
            cache.tags = list || [];
            var rows = list.map(function (t) {
                return '<tr><td>' + t.id + '</td><td><strong>' + esc(t.name) + '</strong></td>'
                    + '<td><span class="badge badge-brand">' + esc(tagCategoryLabel(t.category)) + '</span></td>'
                    + '<td><button type="button" class="btn btn-danger btn-sm js-del-tag" data-id="' + t.id + '">删除</button></td></tr>';
            }).join('') || '<tr><td colspan="4" style="text-align:center;color:var(--ink-muted);padding:24px;">暂无标签</td></tr>';
            $('#tag-tbody').html(rows);
        });
    }

    $(document).on('click', '.js-del-tag', function () {
        var id = Number($(this).data('id'));
        if (!window.confirm('删除标签将同步移除其与课程和知识点的关联，确认删除吗？')) return;
        PLPS.api({ url: '/api/admin/tags/' + id, method: 'DELETE' })
            .done(function () { PLPS.showToast('标签已删除', 'success'); refreshBaseCache().always(loadTagRows); })
            .fail(function (m) { PLPS.showToast(m, 'error'); });
    });

    /* ============================================================
     *  预警规则与系统设置 (/admin/system)
     * ============================================================ */
    function renderSystemSettings() {
        $('#app-content').html(
            '<section class="panel">'
            + '<div class="panel-header"><div><h2 class="panel-title">进度预警规则配置</h2>'
            + '<p class="panel-desc">设置连续未学习天数、进度落后百分比等触发阈值，命中规则时自动向学员及指导教师发送提醒。</p></div>'
            + '<button type="button" id="btn-new-rule" class="btn btn-primary">+ 新增预警规则</button></div>'
            + '<div class="table-wrap"><table class="data-table"><thead><tr>'
            + '<th>规则编码</th><th>规则名称</th><th>触发阈值</th><th>预警级别</th><th>状态</th><th>操作</th>'
            + '</tr></thead><tbody id="rule-tbody"><tr><td colspan="6" style="text-align:center;color:var(--ink-muted);">正在加载...</td></tr></tbody></table></div></section>'
        );
        loadWarningRules();
        $('#btn-new-rule').on('click', function () { openRuleModal(null); });
    }

    function loadWarningRules() {
        PLPS.api({ url: '/api/admin/warning-rules' }).done(function (list) {
            var rows = list.map(function (r) {
                var unitText = r.unit === 'DAYS' ? '天' : '%';
                return '<tr>'
                    + '<td><code>' + esc(r.ruleCode) + '</code></td>'
                    + '<td><strong>' + esc(r.ruleName) + '</strong></td>'
                    + '<td><strong>' + r.thresholdValue + '</strong> ' + unitText + '</td>'
                    + '<td>' + warningLevelBadge(r.warningLevel) + '</td>'
                    + '<td>' + PLPS.statusBadge(r.enabled) + '</td>'
                    + '<td><button type="button" class="btn btn-secondary btn-sm js-edit-rule" data-rule=\'' + esc(JSON.stringify(r)) + '\'>调整阈值</button></td>'
                    + '</tr>';
            }).join('') || '<tr><td colspan="6" style="text-align:center;color:var(--ink-muted);padding:26px;">暂无预警规则</td></tr>';
            $('#rule-tbody').html(rows);
        });
    }

    $(document).on('click', '.js-edit-rule', function () {
        openRuleModal(JSON.parse($(this).attr('data-rule')));
    });

    function openRuleModal(rule) {
        var body = '<div id="wrm-err" class="alert alert-danger" style="display:none;"></div>'
            + '<div class="form-row">'
            + '<div class="form-group"><label class="form-label">规则编码 <span class="req">*</span></label>'
            + '<input id="wrm-code" class="form-control" value="' + esc(rule ? rule.ruleCode : '') + '"' + (rule ? ' disabled' : '') + ' placeholder="如 QUIZ_FAIL_STREAK"></div>'
            + '<div class="form-group"><label class="form-label">预警级别</label>'
            + '<select id="wrm-level" class="form-control"><option value="HIGH">高优先级</option><option value="MEDIUM">中优先级</option><option value="LOW">低优先级</option></select></div>'
            + '</div>'
            + '<div class="form-group"><label class="form-label">规则名称 <span class="req">*</span></label>'
            + '<input id="wrm-name" class="form-control" value="' + esc(rule ? rule.ruleName : '') + '"></div>'
            + '<div class="form-row">'
            + '<div class="form-group"><label class="form-label">触发阈值 <span class="req">*</span></label>'
            + '<input id="wrm-val" type="number" step="0.5" min="0.5" class="form-control" value="' + (rule ? rule.thresholdValue : 3) + '"></div>'
            + '<div class="form-group"><label class="form-label">单位</label>'
            + '<select id="wrm-unit" class="form-control"><option value="DAYS">天</option><option value="PERCENT">百分比 (%)</option></select></div>'
            + '</div>'
            + '<div class="form-group"><label class="form-label">启用状态</label>'
            + '<select id="wrm-enabled" class="form-control"><option value="1">启用</option><option value="0">停用</option></select></div>';
        var footer = '<button type="button" id="dyn-modal-cancel" class="btn btn-secondary">取消</button>'
            + '<button type="button" id="wrm-save" class="btn btn-primary">保存配置</button>';
        showModal(rule ? '调整预警规则阈值' : '新增预警规则', body, footer, false);

        if (rule) {
            $('#wrm-level').val(rule.warningLevel);
            $('#wrm-unit').val(rule.unit);
            $('#wrm-enabled').val(String(rule.enabled));
        }

        $('#wrm-save').on('click', function () {
            var payload = {
                ruleCode: $.trim($('#wrm-code').val()),
                ruleName: $.trim($('#wrm-name').val()),
                thresholdValue: Number($('#wrm-val').val()),
                unit: $('#wrm-unit').val(),
                warningLevel: $('#wrm-level').val(),
                enabled: Number($('#wrm-enabled').val())
            };
            if (!payload.ruleName || !(payload.thresholdValue > 0)) {
                $('#wrm-err').text('请填写规则名称并输入大于 0 的阈值').show();
                return;
            }
            var req = rule
                ? { url: '/api/admin/warning-rules/' + rule.id, method: 'PUT', data: payload }
                : { url: '/api/admin/warning-rules', method: 'POST', data: payload };
            PLPS.api(req).done(function () {
                closeModal();
                PLPS.showToast('预警规则已保存', 'success');
                loadWarningRules();
            }).fail(function (m) { $('#wrm-err').text(m).show(); });
        });
    }

    return {
        renderContentManagement: renderContentManagement,
        renderSystemSettings: renderSystemSettings
    };
})(jQuery);
