(function ($) {
    'use strict';

    var state = {
        user: null,
        teachers: [],
        userQuery: { keyword: '', role: '', status: '', page: 1, size: 10 },
        userPage: null
    };

    function openModal(id) {
        $('#' + id).addClass('open');
    }

    function closeModal(id) {
        $('#' + id).removeClass('open');
    }

    $(document).on('click', '[data-close-modal]', function () {
        closeModal($(this).data('close-modal'));
    });

    $(document).on('click', '.modal-backdrop', function (e) {
        if (e.target === this) {
            $(this).removeClass('open');
        }
    });

    function renderShell(user) {
        state.user = user;
        var initial = (user.realName || user.username || '用').charAt(0);
        $('#user-avatar').text(initial);
        $('#user-real-name').text(user.realName + '（' + user.username + '）');
        $('#user-role-badge').html(PLPS.roleBadge(user.role));
        $('#sidebar-role-note').text('当前身份：' + user.roleLabel);

        var currentPath = window.location.pathname;
        var navHtml = '';
        (user.menus || []).forEach(function (item) {
            var isActive = item.path === currentPath;
            var tagHtml = item.badge ? '<span class="nav-tag">' + PLPS.escapeHtml(item.badge) + '</span>' : '';
            navHtml += '<a class="nav-item' + (isActive ? ' active' : '') + '" href="' + PLPS.escapeHtml(item.path) + '">'
                + '<span>' + PLPS.escapeHtml(item.label) + '</span>' + tagHtml + '</a>';
        });
        $('#sidebar-nav').html(navHtml);
    }

    function setPageTitle(title) {
        $('#page-title').text(title);
        document.title = title + ' - 个性化学习路径规划与进度追踪系统';
    }

    function renderWorkbench() {
        var user = state.user;
        setPageTitle('工作台首页');

        if (user.role === 'ADMIN') {
            $('#app-content').html(
                '<div class="stat-grid" id="admin-stats">'
                + '<div class="stat-card"><div class="stat-label">系统总账号数</div><div class="stat-value" id="st-total">--</div><div class="stat-note">学员、教师与管理员总数</div></div>'
                + '<div class="stat-card"><div class="stat-label">在学学员数</div><div class="stat-value" id="st-students">--</div><div class="stat-note">参与路径规划与进度追踪</div></div>'
                + '<div class="stat-card"><div class="stat-label">指导教师数</div><div class="stat-value" id="st-teachers">--</div><div class="stat-note">负责路径审核与预警干预</div></div>'
                + '<div class="stat-card"><div class="stat-label">正常启用账号</div><div class="stat-value" id="st-active">--</div><div class="stat-note">当前可正常登录系统</div></div>'
                + '</div>'
                + '<section class="panel">'
                + '<div class="panel-header"><div><h2 class="panel-title">常用管理入口</h2>'
                + '<p class="panel-desc">统一维护用户账号、角色权限与学员指导关系，保障教学管理有序开展。</p></div>'
                + '<a class="btn btn-primary" href="/admin/users">进入用户与权限管理</a></div>'
                + '<div class="kv-grid">'
                + '<div class="kv-item"><div class="kv-label">账号与师生管理</div><div class="kv-value">新增、编辑或停用账号，并为学员分配指导教师</div></div>'
                + '<div class="kv-item"><div class="kv-label">课程与模板维护</div><div class="kv-value">管理课程、章节、知识点、题库与路径模板</div></div>'
                + '<div class="kv-item"><div class="kv-label">预警与数据看板</div><div class="kv-value">配置进度预警阈值，查看整体完课率与薄弱分布</div></div>'
                + '</div></section>'
            );
            PLPS.api({ url: '/api/admin/users', data: { page: 1, size: 100 } }).done(function (res) {
                var items = res.items || [];
                var students = items.filter(function (u) { return u.role === 'STUDENT'; }).length;
                var teachers = items.filter(function (u) { return u.role === 'TEACHER'; }).length;
                var active = items.filter(function (u) { return Number(u.status) === 1; }).length;
                $('#st-total').text(res.total);
                $('#st-students').text(students);
                $('#st-teachers').text(teachers);
                $('#st-active').text(active);
            });
            return;
        }

        if (user.role === 'TEACHER') {
            $('#app-content').html(
                '<div class="stat-grid">'
                + '<div class="stat-card"><div class="stat-label">所辖学员总数</div><div class="stat-value" id="tc-count">--</div><div class="stat-note">当前名下指导的学员</div></div>'
                + '<div class="stat-card"><div class="stat-label">已完成入学测评</div><div class="stat-value" id="tc-assessed">--</div><div class="stat-note">已建立学员画像</div></div>'
                + '<div class="stat-card"><div class="stat-label">待完成入学测评</div><div class="stat-value" id="tc-unassessed">--</div><div class="stat-note">需提醒完成入学测评</div></div>'
                + '</div>'
                + '<section class="panel">'
                + '<div class="panel-header"><div><h2 class="panel-title">所辖学员概况</h2>'
                + '<p class="panel-desc">查看所辖学员的学习目标、每周投入时长与测评进度。</p></div>'
                + '<a class="btn btn-primary" href="/teacher/students">查看全部所辖学员</a></div>'
                + '<div id="tc-student-preview">正在加载所辖学员...</div>'
                + '</section>'
            );
            PLPS.api({ url: '/api/teacher/students' }).done(function (list) {
                $('#tc-count').text(list.length);
                var assessed = list.filter(function (s) { return Number(s.entranceAssessed) === 1; }).length;
                $('#tc-assessed').text(assessed);
                $('#tc-unassessed').text(Math.max(0, list.length - assessed));
                if (!list.length) {
                    $('#tc-student-preview').html('<div class="empty-state"><p>当前暂无绑定到您名下的学员。</p></div>');
                    return;
                }
                var rows = list.map(function (s) {
                    return '<tr>'
                        + '<td><strong>' + PLPS.escapeHtml(s.realName) + '</strong> <span style="color:var(--ink-muted)">(' + PLPS.escapeHtml(s.username) + ')</span></td>'
                        + '<td>' + PLPS.escapeHtml(s.learningGoal || '暂未设置学习目标') + '</td>'
                        + '<td>' + (s.weeklyStudyHours || 6) + ' 小时/周</td>'
                        + '<td>' + (Number(s.entranceAssessed) === 1 ? '<span class="badge badge-ok">已测评</span>' : '<span class="badge badge-warn">待入学测评</span>') + '</td>'
                        + '<td><a class="btn btn-secondary btn-sm" href="/students/' + s.studentId + '/archive">查看档案</a></td>'
                        + '</tr>';
                }).join('');
                $('#tc-student-preview').html(
                    '<div class="table-wrap"><table class="data-table"><thead><tr>'
                    + '<th>学员</th><th>学习目标</th><th>每周投入</th><th>入学测评</th><th>操作</th>'
                    + '</tr></thead><tbody>' + rows + '</tbody></table></div>'
                );
            });
            return;
        }

        // STUDENT
        var notice = user.entranceAssessed
            ? '<div class="alert alert-info">您已完成入学测评，可随时查看个人学习路径与学习档案。</div>'
            : '<div class="alert alert-info">您尚未完成入学测评，完成测评并设置学习目标后，系统将为您生成个性化学习路径。</div>';

        $('#app-content').html(
            notice
            + '<section class="panel">'
            + '<div class="panel-header"><div><h2 class="panel-title">我的学习概览</h2>'
            + '<p class="panel-desc">查看您的学习目标、每周计划时长与指导教师信息。</p></div>'
            + '<a class="btn btn-primary" href="/students/' + user.id + '/archive">查看个人学习档案</a></div>'
            + '<div id="stu-profile-box" class="kv-grid">正在加载个人画像...</div>'
            + '</section>'
        );
        PLPS.api({ url: '/api/students/' + user.id + '/profile' }).done(function (p) {
            $('#stu-profile-box').html(
                '<div class="kv-item"><div class="kv-label">学员姓名</div><div class="kv-value">' + PLPS.escapeHtml(p.realName) + '</div></div>'
                + '<div class="kv-item"><div class="kv-label">指导教师</div><div class="kv-value">' + PLPS.escapeHtml(p.advisorTeacherName || '待管理员分配') + '</div></div>'
                + '<div class="kv-item"><div class="kv-label">每周可投入时长</div><div class="kv-value">' + (p.weeklyStudyHours || 6) + ' 小时</div></div>'
                + '<div class="kv-item"><div class="kv-label">学习偏好</div><div class="kv-value">' + PLPS.escapeHtml(PLPS.preferenceLabel(p.learningPreference)) + '</div></div>'
                + '<div class="kv-item" style="grid-column:1 / -1;"><div class="kv-label">当前学习目标</div><div class="kv-value">' + PLPS.escapeHtml(p.learningGoal || '暂未设置') + '</div></div>'
            );
        });
    }

    /* ========= 管理员：用户与权限管理 ========= */
    function renderAdminUsers() {
        setPageTitle('用户与权限管理');
        $('#app-content').html(
            '<section class="panel">'
            + '<div class="panel-header">'
            + '<div><h2 class="panel-title">用户账号与角色权限列表</h2>'
            + '<p class="panel-desc">支持新增、编辑、停用/启用账号，分配角色及为学员绑定指导教师。</p></div>'
            + '<button id="btn-add-user" type="button" class="btn btn-primary">+ 新增用户账号</button>'
            + '</div>'
            + '<div class="toolbar">'
            + '<div class="toolbar-filters">'
            + '<input id="f-keyword" type="text" class="form-control" placeholder="搜索账号 / 姓名 / 手机">'
            + '<select id="f-role" class="form-control">'
            + '<option value="">全部角色</option>'
            + '<option value="STUDENT">学员</option>'
            + '<option value="TEACHER">教师（导师）</option>'
            + '<option value="ADMIN">系统管理员</option>'
            + '</select>'
            + '<select id="f-status" class="form-control">'
            + '<option value="">全部状态</option>'
            + '<option value="1">已启用</option>'
            + '<option value="0">已停用</option>'
            + '</select>'
            + '<button id="btn-search-users" type="button" class="btn btn-secondary">筛选查询</button>'
            + '</div>'
            + '</div>'
            + '<div class="table-wrap"><table class="data-table">'
            + '<thead><tr>'
            + '<th>ID</th><th>登录账号</th><th>真实姓名</th><th>角色</th><th>指导教师</th><th>联系方式</th><th>状态</th><th>操作</th>'
            + '</tr></thead>'
            + '<tbody id="user-table-body"><tr><td colspan="8" style="text-align:center;color:var(--ink-muted);">正在加载...</td></tr></tbody>'
            + '</table></div>'
            + '<div class="pagination">'
            + '<span id="user-page-info">共 0 条记录</span>'
            + '<div class="pagination-controls">'
            + '<button id="btn-prev-page" type="button" class="btn btn-ghost btn-sm">上一页</button>'
            + '<button id="btn-next-page" type="button" class="btn btn-ghost btn-sm">下一页</button>'
            + '</div></div>'
            + '</section>'
        );

        loadTeachersDropdown().always(function () {
            loadUsersTable();
        });

        $('#btn-search-users').on('click', function () {
            state.userQuery.keyword = $.trim($('#f-keyword').val());
            state.userQuery.role = $('#f-role').val();
            state.userQuery.status = $('#f-status').val();
            state.userQuery.page = 1;
            loadUsersTable();
        });

        $('#f-keyword').on('keydown', function (e) {
            if (e.key === 'Enter') {
                $('#btn-search-users').click();
            }
        });

        $('#btn-prev-page').on('click', function () {
            if (state.userQuery.page > 1) {
                state.userQuery.page -= 1;
                loadUsersTable();
            }
        });

        $('#btn-next-page').on('click', function () {
            if (state.userPage && state.userQuery.page * state.userQuery.size < state.userPage.total) {
                state.userQuery.page += 1;
                loadUsersTable();
            }
        });

        $('#btn-add-user').on('click', function () {
            openUserModal(null);
        });
    }

    function loadTeachersDropdown() {
        return PLPS.api({ url: '/api/admin/teachers' }).done(function (list) {
            state.teachers = list || [];
            var opts = '<option value="">暂不分配</option>';
            state.teachers.forEach(function (t) {
                opts += '<option value="' + t.id + '">' + PLPS.escapeHtml(t.realName) + ' (' + PLPS.escapeHtml(t.username) + ')</option>';
            });
            $('#uf-advisor').html(opts);
        });
    }

    function loadUsersTable() {
        var params = {
            page: state.userQuery.page,
            size: state.userQuery.size
        };
        if (state.userQuery.keyword) params.keyword = state.userQuery.keyword;
        if (state.userQuery.role) params.role = state.userQuery.role;
        if (state.userQuery.status !== '') params.status = state.userQuery.status;

        PLPS.api({ url: '/api/admin/users', data: params }).done(function (pageRes) {
            state.userPage = pageRes;
            var items = pageRes.items || [];
            if (!items.length) {
                $('#user-table-body').html('<tr><td colspan="8" style="text-align:center;color:var(--ink-muted);padding:28px;">未找到符合条件的用户账号</td></tr>');
            } else {
                var html = items.map(function (u) {
                    var contact = [u.phone, u.email].filter(Boolean).join(' / ') || '-';
                    var advisor = u.role === 'STUDENT'
                        ? (u.advisorTeacherName ? PLPS.escapeHtml(u.advisorTeacherName) : '<span style="color:var(--ink-muted)">未分配</span>')
                        : '<span style="color:var(--ink-muted)">-</span>';
                    var isSelf = state.user && state.user.id === u.id;
                    var toggleLabel = Number(u.status) === 1 ? '停用' : '启用';
                    var toggleCls = Number(u.status) === 1 ? 'btn-danger' : 'btn-secondary';
                    var archiveBtn = u.role === 'STUDENT'
                        ? '<a class="btn btn-ghost btn-sm" href="/students/' + u.id + '/archive">档案</a>'
                        : '';
                    return '<tr>'
                        + '<td>' + u.id + '</td>'
                        + '<td><strong>' + PLPS.escapeHtml(u.username) + '</strong></td>'
                        + '<td>' + PLPS.escapeHtml(u.realName) + '</td>'
                        + '<td>' + PLPS.roleBadge(u.role) + '</td>'
                        + '<td>' + advisor + '</td>'
                        + '<td>' + PLPS.escapeHtml(contact) + '</td>'
                        + '<td>' + PLPS.statusBadge(u.status) + '</td>'
                        + '<td><div class="action-group">'
                        + '<button type="button" class="btn btn-secondary btn-sm js-edit-user" data-id="' + u.id + '">编辑</button>'
                        + '<button type="button" class="btn btn-ghost btn-sm js-reset-pwd" data-id="' + u.id + '" data-name="' + PLPS.escapeHtml(u.realName) + '">改密</button>'
                        + archiveBtn
                        + '<button type="button" class="btn ' + toggleCls + ' btn-sm js-toggle-status" data-id="' + u.id + '" data-status="' + u.status + '" data-name="' + PLPS.escapeHtml(u.realName) + '"' + (isSelf ? ' disabled title="不能停用当前登录账号"' : '') + '>' + toggleLabel + '</button>'
                        + '</div></td>'
                        + '</tr>';
                }).join('');
                $('#user-table-body').html(html);
            }

            var totalPages = Math.max(1, Math.ceil(pageRes.total / pageRes.size));
            $('#user-page-info').text('共 ' + pageRes.total + ' 条记录 · 第 ' + pageRes.page + ' / ' + totalPages + ' 页');
            $('#btn-prev-page').prop('disabled', pageRes.page <= 1);
            $('#btn-next-page').prop('disabled', pageRes.page >= totalPages);
        }).fail(function (msg) {
            PLPS.showToast(msg, 'error');
        });
    }

    function toggleAdvisorVisibility() {
        var role = $('#uf-role').val();
        $('#uf-advisor-wrap').toggle(role === 'STUDENT');
    }

    function openUserModal(user) {
        $('#user-form-error').hide();
        if (user) {
            $('#user-modal-title').text('编辑用户账号：' + user.username);
            $('#uf-id').val(user.id);
            $('#uf-username').val(user.username).prop('disabled', true);
            $('#uf-real-name').val(user.realName || '');
            $('#uf-role').val(user.role || 'STUDENT');
            $('#uf-status').val(String(user.status));
            $('#uf-password').val('');
            $('#uf-password-wrap').hide();
            $('#uf-advisor').val(user.advisorTeacherId ? String(user.advisorTeacherId) : '');
            $('#uf-email').val(user.email || '');
            $('#uf-phone').val(user.phone || '');
        } else {
            $('#user-modal-title').text('新增用户账号');
            $('#uf-id').val('');
            $('#uf-username').val('').prop('disabled', false);
            $('#uf-real-name').val('');
            $('#uf-role').val('STUDENT');
            $('#uf-status').val('1');
            $('#uf-password').val('');
            $('#uf-password-wrap').show();
            $('#uf-advisor').val('');
            $('#uf-email').val('');
            $('#uf-phone').val('');
        }
        toggleAdvisorVisibility();
        openModal('user-modal');
    }

    $('#uf-role').on('change', toggleAdvisorVisibility);

    $(document).on('click', '.js-edit-user', function () {
        var id = Number($(this).data('id'));
        var target = (state.userPage && state.userPage.items || []).find(function (u) { return u.id === id; });
        if (target) {
            openUserModal(target);
        }
    });

    $(document).on('click', '.js-toggle-status', function () {
        var id = Number($(this).data('id'));
        var currentStatus = Number($(this).data('status'));
        var name = $(this).data('name');
        var nextStatus = currentStatus === 1 ? 0 : 1;
        var actionText = nextStatus === 1 ? '启用' : '停用';
        if (!window.confirm('确认要' + actionText + '用户「' + name + '」的账号吗？')) {
            return;
        }
        PLPS.api({
            url: '/api/admin/users/' + id + '/status',
            method: 'PUT',
            data: { status: nextStatus }
        }).done(function () {
            PLPS.showToast('账号已' + actionText, 'success');
            loadTeachersDropdown();
            loadUsersTable();
        }).fail(function (msg) {
            PLPS.showToast(msg, 'error');
        });
    });

    $(document).on('click', '.js-reset-pwd', function () {
        $('#reset-pwd-error').hide();
        $('#rp-user-id').val($(this).data('id'));
        $('#rp-user-desc').text('正在为用户「' + $(this).data('name') + '」重置登录密码：');
        $('#rp-password').val('');
        openModal('reset-pwd-modal');
    });

    $('#user-form').on('submit', function (e) {
        e.preventDefault();
        $('#user-form-error').hide();
        var id = $('#uf-id').val();
        var role = $('#uf-role').val();
        var advisorVal = $('#uf-advisor').val();

        var payload = {
            realName: $.trim($('#uf-real-name').val()),
            role: role,
            status: Number($('#uf-status').val()),
            email: $.trim($('#uf-email').val()),
            phone: $.trim($('#uf-phone').val()),
            advisorTeacherId: role === 'STUDENT' && advisorVal ? Number(advisorVal) : null
        };

        if (!payload.realName) {
            $('#user-form-error').text('请填写真实姓名').show();
            return;
        }

        var reqOptions;
        if (id) {
            reqOptions = { url: '/api/admin/users/' + id, method: 'PUT', data: payload };
        } else {
            payload.username = $.trim($('#uf-username').val());
            payload.password = $('#uf-password').val();
            if (!payload.username || payload.username.length < 3) {
                $('#user-form-error').text('登录账号长度需不少于 3 个字符').show();
                return;
            }
            if (!payload.password || payload.password.length < 6) {
                $('#user-form-error').text('初始密码长度需不少于 6 个字符').show();
                return;
            }
            reqOptions = { url: '/api/admin/users', method: 'POST', data: payload };
        }

        $('#uf-submit-btn').prop('disabled', true);
        PLPS.api(reqOptions).done(function () {
            closeModal('user-modal');
            PLPS.showToast(id ? '账号信息已更新' : '新账号创建成功', 'success');
            loadTeachersDropdown();
            loadUsersTable();
        }).fail(function (msg) {
            $('#user-form-error').text(msg).show();
        }).always(function () {
            $('#uf-submit-btn').prop('disabled', false);
        });
    });

    $('#reset-pwd-form').on('submit', function (e) {
        e.preventDefault();
        $('#reset-pwd-error').hide();
        var userId = $('#rp-user-id').val();
        var newPassword = $('#rp-password').val();
        if (!newPassword || newPassword.length < 6) {
            $('#reset-pwd-error').text('新密码长度需不少于 6 位').show();
            return;
        }
        $('#rp-submit-btn').prop('disabled', true);
        PLPS.api({
            url: '/api/admin/users/' + userId + '/reset-password',
            method: 'PUT',
            data: { newPassword: newPassword }
        }).done(function () {
            closeModal('reset-pwd-modal');
            PLPS.showToast('密码已重置', 'success');
        }).fail(function (msg) {
            $('#reset-pwd-error').text(msg).show();
        }).always(function () {
            $('#rp-submit-btn').prop('disabled', false);
        });
    });

    /* ========= 教师：所辖学员列表 ========= */
    function renderManagedStudents() {
        setPageTitle('所辖学员档案');
        $('#app-content').html(
            '<section class="panel">'
            + '<div class="panel-header"><div><h2 class="panel-title">所辖学员名单</h2>'
            + '<p class="panel-desc">仅展示分配给当前指导教师的学员（管理员可查看全部学员）。</p></div></div>'
            + '<div id="managed-students-body">正在加载...</div>'
            + '</section>'
        );
        PLPS.api({ url: '/api/teacher/students' }).done(function (list) {
            if (!list.length) {
                $('#managed-students-body').html('<div class="empty-state"><h3>暂无所辖学员</h3><p>请联系系统管理员在「用户与权限管理」中为学员分配指导教师。</p></div>');
                return;
            }
            var rows = list.map(function (s) {
                return '<tr>'
                    + '<td>' + s.studentId + '</td>'
                    + '<td><strong>' + PLPS.escapeHtml(s.realName) + '</strong> (' + PLPS.escapeHtml(s.username) + ')</td>'
                    + '<td>' + PLPS.escapeHtml(s.advisorTeacherName || '-') + '</td>'
                    + '<td>' + PLPS.escapeHtml(s.learningGoal || '暂未设置') + '</td>'
                    + '<td>' + (s.weeklyStudyHours || 6) + ' 小时/周</td>'
                    + '<td>' + (Number(s.entranceAssessed) === 1 ? '<span class="badge badge-ok">已完成</span>' : '<span class="badge badge-warn">未测评</span>') + '</td>'
                    + '<td><a class="btn btn-primary btn-sm" href="/students/' + s.studentId + '/archive">查看档案</a></td>'
                    + '</tr>';
            }).join('');
            $('#managed-students-body').html(
                '<div class="table-wrap"><table class="data-table"><thead><tr>'
                + '<th>学员ID</th><th>学员信息</th><th>指导教师</th><th>学习目标</th><th>每周时长</th><th>入学测评</th><th>操作</th>'
                + '</tr></thead><tbody>' + rows + '</tbody></table></div>'
            );
        }).fail(function (msg) {
            $('#managed-students-body').html('<div class="alert alert-danger">' + PLPS.escapeHtml(msg) + '</div>');
        });
    }

    /* ========= 学员学习档案页 ========= */
    function renderStudentArchive(studentId) {
        setPageTitle('学员个人学习档案');
        $('#app-content').html(
            '<section class="panel">'
            + '<div class="panel-header"><div><h2 class="panel-title">学员学习档案与画像</h2>'
            + '<p class="panel-desc">查看学员基础资料、学习目标、每周投入时长及入学测评概况。</p></div>'
            + '<a class="btn btn-secondary btn-sm" href="/">返回工作台</a></div>'
            + '<div id="archive-detail-body">正在加载档案...</div>'
            + '</section>'
        );
        PLPS.api({ url: '/api/students/' + studentId + '/profile' }).done(function (p) {
            $('#archive-detail-body').html(
                '<div class="kv-grid">'
                + '<div class="kv-item"><div class="kv-label">学员姓名</div><div class="kv-value">' + PLPS.escapeHtml(p.realName) + '</div></div>'
                + '<div class="kv-item"><div class="kv-label">登录账号</div><div class="kv-value">' + PLPS.escapeHtml(p.username) + '</div></div>'
                + '<div class="kv-item"><div class="kv-label">账号状态</div><div class="kv-value">' + PLPS.statusBadge(p.status) + '</div></div>'
                + '<div class="kv-item"><div class="kv-label">指导教师</div><div class="kv-value">' + PLPS.escapeHtml(p.advisorTeacherName || '暂未分配') + '</div></div>'
                + '<div class="kv-item"><div class="kv-label">每周可投入学时</div><div class="kv-value">' + (p.weeklyStudyHours || 6) + ' 小时</div></div>'
                + '<div class="kv-item"><div class="kv-label">学习偏好</div><div class="kv-value">' + PLPS.escapeHtml(PLPS.preferenceLabel(p.learningPreference)) + '</div></div>'
                + '<div class="kv-item"><div class="kv-label">入学测评状态</div><div class="kv-value">' + (Number(p.entranceAssessed) === 1 ? '<span class="badge badge-ok">已完成</span>' : '<span class="badge badge-warn">待完成</span>') + '</div></div>'
                + '<div class="kv-item"><div class="kv-label">联系方式</div><div class="kv-value">' + PLPS.escapeHtml([p.phone, p.email].filter(Boolean).join(' / ') || '-') + '</div></div>'
                + '<div class="kv-item" style="grid-column:1 / -1;"><div class="kv-label">学习目标</div><div class="kv-value">' + PLPS.escapeHtml(p.learningGoal || '暂未设置学习目标') + '</div></div>'
                + '</div>'
            );
        }).fail(function (msg) {
            $('#archive-detail-body').html('<div class="alert alert-danger">' + PLPS.escapeHtml(msg) + '</div>');
        });
    }

    function renderEmptyModule(path) {
        var metaMap = {
            '/admin/content': { title: '课程与内容管理', emptyTitle: '暂无课程与题库内容', desc: '当前尚未录入课程、章节、知识点或路径模板数据。' },
            '/admin/system': { title: '预警规则与系统设置', emptyTitle: '暂无自定义系统配置', desc: '当前使用系统默认预警规则与基础参数。' },
            '/student/assessment': { title: '入学测评', emptyTitle: '暂无可用入学测评试卷', desc: '请联系管理员或指导教师配置测评题库后再开始作答。' },
            '/student/path': { title: '我的学习路径', emptyTitle: '暂无已生效的学习路径', desc: '完成入学测评并经指导教师审核通过后，您的个性化学习路径将显示在此处。' },
            '/teacher/paths': { title: '路径审核与管理', emptyTitle: '暂无待审核或生效中的学员路径', desc: '当所辖学员完成入学测评并提交学习路径后，可在此进行审核与微调。' },
            '/messages': { title: '消息中心', emptyTitle: '暂无站内消息', desc: '路径审核、调整、进度预警与重排通知将集中展示在此处。' },
            '/student/checkin': { title: '学习打卡与测验', emptyTitle: '暂无待学习课时', desc: '学习路径生效后，可按阶段进行每日打卡、作业与测验提交。' },
            '/student/reports': { title: '学习报告与档案', emptyTitle: '暂无周报与月报记录', desc: '开始学习打卡与测验后，系统将按周期汇总学习趋势与薄弱知识点。' },
            '/teacher/warnings': { title: '进度预警与干预', emptyTitle: '暂无进度预警记录', desc: '所辖学员触发学习进度预警后，可在此进行批注辅导或干预处理。' },
            '/admin/dashboard': { title: '全局数据看板', emptyTitle: '暂无统计数据', desc: '学员开始学习与测评后，此处将汇总展示完课率、平均进度与薄弱知识点分布。' }
        };
        var info = metaMap[path] || { title: '功能页面', emptyTitle: '暂无数据', desc: '当前页面暂无可展示的业务记录。' };
        setPageTitle(info.title);
        $('#app-content').html(
            '<section class="panel"><div class="empty-state">'
            + '<h3>' + PLPS.escapeHtml(info.emptyTitle) + '</h3>'
            + '<p style="max-width:480px;margin:0 auto 20px;">' + PLPS.escapeHtml(info.desc) + '</p>'
            + '<a class="btn btn-secondary" href="/">返回工作台首页</a>'
            + '</div></section>'
        );
    }

    function dispatchRoute() {
        var path = window.location.pathname;
        if (path === '/') {
            renderWorkbench();
            return;
        }
        if (path === '/admin/users') {
            renderAdminUsers();
            return;
        }
        if (path === '/admin/content' && window.PLPS_CONTENT) {
            setPageTitle('课程与内容管理');
            window.PLPS_CONTENT.renderContentManagement();
            return;
        }
        if (path === '/admin/system' && window.PLPS_CONTENT) {
            setPageTitle('预警规则与系统设置');
            window.PLPS_CONTENT.renderSystemSettings();
            return;
        }
        if (path === '/teacher/students') {
            renderManagedStudents();
            return;
        }
        var archiveMatch = path.match(/^\/students\/(\d+)\/archive$/);
        if (archiveMatch) {
            renderStudentArchive(Number(archiveMatch[1]));
            return;
        }
        renderEmptyModule(path);
    }

    $('#logout-btn').on('click', function () {
        PLPS.api({ url: '/api/auth/logout', method: 'POST' }).always(function () {
            window.location.href = '/login';
        });
    });

    PLPS.api({ url: '/api/auth/me' }).done(function (user) {
        renderShell(user);
        dispatchRoute();
    }).fail(function () {
        window.location.href = '/login';
    });
})(jQuery);
