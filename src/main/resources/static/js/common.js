window.PLPS = (function ($) {
    'use strict';

    function escapeHtml(text) {
        if (text === null || text === undefined) return '';
        return String(text)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function showToast(message, type) {
        var $container = $('#toast-container');
        if (!$container.length) {
            $container = $('<div id="toast-container" class="toast-container"></div>').appendTo('body');
        }
        var cls = type === 'error' ? 'toast-error' : (type === 'success' ? 'toast-success' : '');
        var $toast = $('<div class="toast ' + cls + '"></div>').text(message);
        $container.append($toast);
        setTimeout(function () {
            $toast.fadeOut(220, function () { $toast.remove(); });
        }, 2800);
    }

    function api(options) {
        var deferred = $.Deferred();
        $.ajax({
            url: options.url,
            method: options.method || 'GET',
            contentType: options.data && options.method && options.method !== 'GET'
                ? 'application/json;charset=UTF-8'
                : undefined,
            data: options.data && options.method && options.method !== 'GET'
                ? JSON.stringify(options.data)
                : options.data,
            dataType: 'json'
        }).done(function (res) {
            if (res && res.code === 200) {
                deferred.resolve(res.data, res);
            } else {
                var msg = (res && res.message) ? res.message : '操作失败';
                deferred.reject(msg, res);
            }
        }).fail(function (xhr) {
            if (xhr.status === 401 && window.location.pathname !== '/login') {
                window.location.href = '/login?next=' + encodeURIComponent(window.location.pathname + window.location.search);
                return;
            }
            var msg = '网络异常，请稍后重试';
            if (xhr.responseJSON && xhr.responseJSON.message) {
                msg = xhr.responseJSON.message;
            } else if (xhr.status === 403) {
                msg = '权限不足，无权执行该操作';
            }
            deferred.reject(msg, xhr.responseJSON);
        });
        return deferred.promise();
    }

    function roleBadge(role) {
        if (role === 'ADMIN') return '<span class="badge badge-brand">系统管理员</span>';
        if (role === 'TEACHER') return '<span class="badge badge-info">教师（导师）</span>';
        if (role === 'STUDENT') return '<span class="badge badge-neutral">学员</span>';
        return '<span class="badge badge-neutral">' + escapeHtml(role) + '</span>';
    }

    function statusBadge(status) {
        if (Number(status) === 1) return '<span class="badge badge-ok">已启用</span>';
        return '<span class="badge badge-danger">已停用</span>';
    }

    function preferenceLabel(pref) {
        var map = {
            VIDEO: '视频优先',
            DOC: '文档优先',
            PRACTICE: '刷题实战优先',
            BALANCED: '均衡学习'
        };
        return map[pref] || pref || '均衡学习';
    }

    return {
        escapeHtml: escapeHtml,
        showToast: showToast,
        api: api,
        roleBadge: roleBadge,
        statusBadge: statusBadge,
        preferenceLabel: preferenceLabel
    };
})(jQuery);
