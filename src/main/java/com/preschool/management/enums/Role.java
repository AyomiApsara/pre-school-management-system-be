package com.preschool.management.enums;

/**
 * User role enumeration for the Preschool Management System.
 * Defines the available user roles with their descriptions.
 */
public enum Role {
    /**
     * Administrator role - Full system access and management capabilities.
     */
    ADMIN("Administrator"),

    /**
     * Teacher role - Access to manage classes, students, and curriculum.
     */
    TEACHER("Teacher"),

    /**
     * Parent role - Limited access to view student information and activities.
     */
    PARENT("Parent");

    private final String displayName;

    /**
     * Constructs a Role enum with a display name.
     *
     * @param displayName the human-readable name for the role
     */
    Role(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Gets the display name for this role.
     *
     * @return the display name
     */
    public String getDisplayName() {
        return displayName;
    }
}
