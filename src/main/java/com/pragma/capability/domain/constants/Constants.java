package com.pragma.capability.domain.constants;

public final class Constants {
    private Constants() {
        throw new IllegalStateException("Utility class");
    }

    public static final int MAX_NAME_LENGTH = 50;
    public static final int MAX_DESCRIPTION_LENGTH = 90;
    public static final int MIN_TECHNOLOGIES = 3;
    public static final int MAX_TECHNOLOGIES = 20;
    public static final int MAX_PAGE_SIZE = 100;

    public static final String SORT_BY_NAME = "name";
    public static final String SORT_BY_TECHNOLOGY_COUNT = "technologyCount";
    public static final String SORT_ASC = "asc";
    public static final String SORT_DESC = "desc";
}
