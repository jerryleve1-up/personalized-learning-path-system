package com.plps.auth.dto;

import java.util.List;

public class LoginResponse {

    private Long id;
    private String username;
    private String realName;
    private String role;
    private String roleLabel;
    private String email;
    private String phone;
    private Boolean entranceAssessed;
    private List<MenuItem> menus;

    public static class MenuItem {
        private String key;
        private String label;
        private String path;
        private String badge;
        private boolean ready;

        public MenuItem() {
        }

        public MenuItem(String key, String label, String path, String badge, boolean ready) {
            this.key = key;
            this.label = label;
            this.path = path;
            this.badge = badge;
            this.ready = ready;
        }

        public String getKey() {
            return key;
        }

        public void setKey(String key) {
            this.key = key;
        }

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }

        public String getPath() {
            return path;
        }

        public void setPath(String path) {
            this.path = path;
        }

        public String getBadge() {
            return badge;
        }

        public void setBadge(String badge) {
            this.badge = badge;
        }

        public boolean isReady() {
            return ready;
        }

        public void setReady(boolean ready) {
            this.ready = ready;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getRoleLabel() {
        return roleLabel;
    }

    public void setRoleLabel(String roleLabel) {
        this.roleLabel = roleLabel;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Boolean getEntranceAssessed() {
        return entranceAssessed;
    }

    public void setEntranceAssessed(Boolean entranceAssessed) {
        this.entranceAssessed = entranceAssessed;
    }

    public List<MenuItem> getMenus() {
        return menus;
    }

    public void setMenus(List<MenuItem> menus) {
        this.menus = menus;
    }
}
